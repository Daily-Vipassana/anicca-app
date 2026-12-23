// Generated from design/system/tokens.json by iosApp/scripts/gen_widget_resources.py. Do not edit.
import SwiftUI

struct Palette {
    let accent: Color
    let accentText: Color
    let onAccent: Color
    let ink: Color
    let inkSoft: Color
    let surface: Color
    let background: Color
    let hairline: Color
    let hairlineFaint: Color
    let futureDay: Color
    let switchOffLight: Color
    static let light = Palette(accent: Color(hex: 0xFC5200), accentText: Color(hex: 0xC2410C), onAccent: Color(hex: 0xFFFFFF), ink: Color(hex: 0x21211F), inkSoft: Color(hex: 0x43423F), surface: Color(hex: 0xFFFFFF), background: Color(hex: 0xF2F1EE), hairline: Color(hex: 0xE0E0DE), hairlineFaint: Color(hex: 0xF0EFEC), futureDay: Color(hex: 0xECEBE7), switchOffLight: Color(hex: 0xC8C7C2))
    static let night = Palette(accent: Color(hex: 0xFC5200), accentText: Color(hex: 0xFF7A45), onAccent: Color(hex: 0xFFFFFF), ink: Color(hex: 0xFFFFFF), inkSoft: Color(hex: 0x5A5954), surface: Color(hex: 0x2A2927), background: Color(hex: 0x1C1C1A), hairline: Color(hex: 0x3D3C39), hairlineFaint: Color(hex: 0x3D3C39), futureDay: Color(hex: 0x3D3C39), switchOffLight: Color(hex: 0x55544F))
}

extension Color {
    init(hex: UInt32) {
        self.init(red: Double(hex >> 16 & 0xFF) / 255, green: Double(hex >> 8 & 0xFF) / 255, blue: Double(hex & 0xFF) / 255)
    }
}
