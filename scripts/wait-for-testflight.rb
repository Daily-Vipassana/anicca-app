# Waits until App Store Connect has finished processing an iPhone build, so it can be installed
# from TestFlight. Used by .github/workflows/ios-build.yml after it sends a branch's build.
#
#   ruby scripts/wait-for-testflight.rb <build number> <path to .p8 key>
#
# Needs ASC_KEY_ID and ASC_ISSUER_ID. Gives up after 45 minutes.
require "base64"
require "json"
require "net/http"
require "openssl"

BUNDLE_ID = "com.dalmia.anicca".freeze
build, key_path = ARGV
key = OpenSSL::PKey::EC.new(File.read(key_path))

# App Store Connect wants a short-lived token signed with the API key (ES256).
def token(key)
  b64 = ->(s) { Base64.urlsafe_encode64(s, padding: false) }
  header = b64.(JSON.generate(alg: "ES256", kid: ENV.fetch("ASC_KEY_ID"), typ: "JWT"))
  now = Time.now.to_i
  payload = b64.(JSON.generate(iss: ENV.fetch("ASC_ISSUER_ID"), iat: now, exp: now + 600, aud: "appstoreconnect-v1"))
  der = key.dsa_sign_asn1(OpenSSL::Digest::SHA256.digest("#{header}.#{payload}"))
  raw = OpenSSL::ASN1.decode(der).value.map { |n| n.value.to_s(2).rjust(32, "\0") }.join
  "#{header}.#{payload}.#{b64.(raw)}"
end

def get(key, path)
  uri = URI("https://api.appstoreconnect.apple.com/v1/#{path}")
  res = Net::HTTP.get_response(uri, "Authorization" => "Bearer #{token(key)}")
  abort "App Store Connect answered #{res.code}: #{res.body}" unless res.is_a?(Net::HTTPSuccess)
  JSON.parse(res.body)["data"]
end

app = get(key, "apps?filter[bundleId]=#{BUNDLE_ID}").first or abort "No app #{BUNDLE_ID} in App Store Connect"
deadline = Time.now + 45 * 60
loop do
  state = get(key, "builds?filter[app]=#{app['id']}&filter[version]=#{build}").first&.dig("attributes", "processingState")
  puts "#{Time.now.utc.strftime('%H:%M:%S')} build #{build}: #{state || 'not in App Store Connect yet'}"
  case state
  when "VALID" then exit 0
  when "FAILED", "INVALID" then abort "Apple could not process build #{build}"
  end
  abort "Build #{build} was still not ready after 45 minutes" if Time.now > deadline
  sleep 30
end
