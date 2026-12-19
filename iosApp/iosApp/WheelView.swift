import SwiftUI
import PickAndPenCore

/// The circle of fifths, drawn by hand on a Canvas.
///
/// Outer ring: major keys. Inner ring: their relative minors. Slices holding a chord from the
/// picked key are lit and labelled with their Roman numeral, and the song's own chords get a white ring.
/// What to draw comes from Kotlin (`Music.wheel`); this view only knows the geometry.
/// Tap a slice to pick that key.
struct WheelView: View {
    let selectedKey: Key
    /// Pass a song to ring the chords it uses.
    var song: SongDraft? = nil
    let onKeySelected: (Key) -> Void

    // How the wheel is split, as fractions of its radius.
    private let outer: CGFloat = 1.0   // edge of the major ring
    private let middle: CGFloat = 0.66 // border between the major and minor rings
    private let inner: CGFloat = 0.38  // edge of the minor ring; inside is the centre label
    private let sliceDegrees: CGFloat = 30

    var body: some View {
        let slices = Music.shared.wheel(selectedKey: selectedKey, song: song)
        GeometryReader { geometry in
            let size = geometry.size
            Canvas { context, size in
                draw(&context, size: size, slices: slices)
            }
            .gesture(SpatialTapGesture().onEnded { tap in
                if let key = hitTest(tap.location, size: size, slices: slices) {
                    Haptics.pick()
                    onKeySelected(key)
                }
            })
        }
        .aspectRatio(1, contentMode: .fit)
        .accessibilityLabel("Circle of fifths, \(selectedKey.name) picked")
    }

    /// The angle in degrees of a slice's middle. 0° points right, so -90° puts C at the top.
    private func angle(_ position: Int) -> CGFloat { -90 + CGFloat(position) * sliceDegrees }

    private func point(_ centre: CGPoint, _ radius: CGFloat, _ degrees: CGFloat) -> CGPoint {
        let radians = degrees * .pi / 180
        return CGPoint(x: centre.x + radius * cos(radians), y: centre.y + radius * sin(radians))
    }

    /// One slice of a ring, as a closed shape: along the outer edge, then back along the inner edge.
    private func slice(_ centre: CGPoint, position: Int, from: CGFloat, to: CGFloat) -> Path {
        let start = angle(position) - sliceDegrees / 2
        let steps = 12
        var path = Path()
        for i in 0...steps {
            let p = point(centre, to, start + sliceDegrees * CGFloat(i) / CGFloat(steps))
            if i == 0 { path.move(to: p) } else { path.addLine(to: p) }
        }
        for i in (0...steps).reversed() {
            path.addLine(to: point(centre, from, start + sliceDegrees * CGFloat(i) / CGFloat(steps)))
        }
        path.closeSubpath()
        return path
    }

    private func fill(for key: WheelKey, majorRing: Bool) -> Color {
        if key.isSelected { return Stage.tonic }
        if key.inKey { return Stage.inKey }
        return majorRing ? Stage.majorRing : Stage.minorRing
    }

    private func draw(_ context: inout GraphicsContext, size: CGSize, slices: [WheelSlice]) {
        let radius = min(size.width, size.height) / 2
        let centre = CGPoint(x: size.width / 2, y: size.height / 2)
        let gap = StrokeStyle(lineWidth: 3)

        for slice in slices {
            let position = Int(slice.position)
            let major = self.slice(centre, position: position, from: middle * radius, to: outer * radius)
            let minor = self.slice(centre, position: position, from: inner * radius, to: middle * radius)
            context.fill(major, with: .color(fill(for: slice.major, majorRing: true)))
            context.fill(minor, with: .color(fill(for: slice.minor, majorRing: false)))
            // Thin lines in the backdrop colour, so each slice reads as its own button.
            context.stroke(major, with: .color(Stage.backdropBottom), style: gap)
            context.stroke(minor, with: .color(Stage.backdropBottom), style: gap)

            label(&context, slice.major, at: point(centre, (outer + middle) / 2 * radius, angle(position)), big: true, ring: 0.135 * radius)
            label(&context, slice.minor, at: point(centre, (middle + inner) / 2 * radius, angle(position)), big: false, ring: 0.1 * radius)
        }

        // The middle: your key and its key signature.
        let centreRadius = inner * radius - 2
        context.fill(Path(ellipseIn: CGRect(x: centre.x - centreRadius, y: centre.y - centreRadius, width: centreRadius * 2, height: centreRadius * 2)),
                     with: .color(Stage.centre))
        drawLines(&context, Music.shared.wheelCentre(key: selectedKey), font: AppFont.make(16, weight: 700),
                  colour: Stage.text, lineHeight: 20, at: centre)
    }

    private func label(_ context: inout GraphicsContext, _ key: WheelKey, at point: CGPoint, big: Bool, ring: CGFloat) {
        let text = key.numeral.map { "\(key.label)\n\($0)" } ?? key.label
        let colour = key.isHome ? Stage.onTonic : (key.inKey ? Stage.onInKey : Stage.text)
        drawLines(&context, text, font: AppFont.make(big ? 18 : 13, weight: key.inKey ? 700 : 400),
                  colour: colour, lineHeight: big ? 19 : 14, at: point)
        if key.marked {
            context.stroke(Path(ellipseIn: CGRect(x: point.x - ring, y: point.y - ring, width: ring * 2, height: ring * 2)),
                           with: .color(.white), lineWidth: 2.5)
        }
    }

    /// Draws text of one or more lines ("D\nIV"), each line centred, the block centred on [point].
    /// A Canvas can only draw plain Text, so we draw each line on its own rather than use multiline alignment.
    private func drawLines(_ context: inout GraphicsContext, _ text: String, font: Font, colour: Color, lineHeight: CGFloat, at point: CGPoint) {
        let lines = text.split(separator: "\n").map(String.init)
        let top = point.y - lineHeight * CGFloat(lines.count - 1) / 2
        for (i, line) in lines.enumerated() {
            context.draw(Text(line).font(font).foregroundColor(colour),
                         at: CGPoint(x: point.x, y: top + lineHeight * CGFloat(i)))
        }
    }

    /// Turns a tap into a key, or nil if it missed the rings. The reverse of drawing: from x and y
    /// we get a distance (which ring) and an angle (which slice).
    private func hitTest(_ tap: CGPoint, size: CGSize, slices: [WheelSlice]) -> Key? {
        let radius = min(size.width, size.height) / 2
        let dx = tap.x - size.width / 2
        let dy = tap.y - size.height / 2
        let distance = (dx * dx + dy * dy).squareRoot() / radius
        // atan2 gives the angle with 0° pointing right. Add 90° so 0° points up, where C is.
        var degrees = atan2(dy, dx) * 180 / .pi + 90
        if degrees < 0 { degrees += 360 }
        let position = Int((degrees / sliceDegrees).rounded()) % 12
        let slice = slices[position]
        if distance >= middle && distance <= outer { return slice.major.key }
        if distance >= inner && distance < middle { return slice.minor.key }
        return nil
    }
}
