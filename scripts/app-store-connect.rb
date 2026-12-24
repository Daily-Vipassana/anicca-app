# Talks to App Store Connect for .github/workflows/ios-prod-build.yml and ios-dev-build.yml. Needs ASC_KEY_ID and ASC_ISSUER_ID.
#
#   ruby scripts/app-store-connect.rb version <version in the repo> <path to .p8 key>
#     Prints the version to label the upload with: the repo's version, or one above the version
#     live on the App Store if that is not lower, because Apple takes no uploads for a live version.
#   ruby scripts/app-store-connect.rb wait <build number> <path to .p8 key>
#     Waits until the build can be installed from TestFlight. Gives up after 45 minutes.
require "base64"
require "json"
require "net/http"
require "openssl"

BUNDLE_ID = "com.dalmia.anicca".freeze
command, arg, key_path = ARGV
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

# "1.0" -> "1.0.1", "1.0.1" -> "1.0.2"
def next_version(version)
  parts = version.split(".").map(&:to_i)
  parts << 0 while parts.size < 3
  parts[-1] += 1
  parts.join(".")
end

app = get(key, "apps?filter[bundleId]=#{BUNDLE_ID}").first or abort "No app #{BUNDLE_ID} in App Store Connect"

if command == "version"
  live = get(key, "apps/#{app['id']}/appStoreVersions?filter[platform]=IOS&limit=50")
         .select { |v| v.dig("attributes", "appVersionState") == "READY_FOR_DISTRIBUTION" || v.dig("attributes", "appStoreState") == "READY_FOR_SALE" }
         .map { |v| v.dig("attributes", "versionString") }
         .max_by { |v| Gem::Version.new(v) }
  candidates = [arg, live && next_version(live)].compact
  puts candidates.max_by { |v| Gem::Version.new(v) }
  exit 0
end

build = arg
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
