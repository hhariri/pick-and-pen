import SwiftUI
import PickAndPenCore

/// A chord chart, the way chord books draw them: strings run top to bottom, the nut is the thick bar
/// at the top, and dots show where fingers go. Above the nut, a ring is an open string and × a muted one.
/// Every dot is labelled with the job its note does (R, 3, b3, 5, b7).
///
/// Right-handed charts put the low E on the left. Left-handed players see it mirrored, low E on the right,
/// which is how the guitar looks when you glance down at it. It's laid out right-handed and flipped in
/// one place, `ChartGeometry.x`. The same drawing as ChordChart.kt in the Compose app.
struct ChordChartView: View {
    let shape: ChartShape
    let leftHanded: Bool
    var width: CGFloat = 170
    /// Strings to mark with a dashed white ring, e.g. the one finger that moved.
    var ringed: Set<Int> = []
    /// The fret at the top of the chart. 1 draws the nut; anything higher is written above it, e.g. "5fr".
    var baseFret: Int = 1
    /// Called with the string that was tapped (0 is low E).
    var onTapString: ((Int) -> Void)? = nil

    private static let fretsShown = 4

    var body: some View {
        let size = CGSize(width: width, height: width * 1.15)
        let g = ChartGeometry(size: size, leftHanded: leftHanded)
        Canvas { context, _ in paint(&context, g) }
            .frame(width: size.width, height: size.height)
            .contentShape(Rectangle())
            .onTapGesture { point in
                guard let onTapString else { return }
                let string = (0..<6).min { abs(g.x($0) - point.x) < abs(g.x($1) - point.x) } ?? 0
                onTapString(string)
            }
            .accessibilityElement()
            .accessibilityLabel("\(shape.symbol) chord chart, \(shape.spaced)" + (leftHanded ? ", left-handed" : ""))
    }

    private func line(_ from: CGPoint, _ to: CGPoint) -> Path {
        var path = Path()
        path.move(to: from)
        path.addLine(to: to)
        return path
    }

    private func circle(_ centre: CGPoint, _ r: CGFloat) -> Path {
        Path(ellipseIn: CGRect(x: centre.x - r, y: centre.y - r, width: r * 2, height: r * 2))
    }

    private func paint(_ c: inout GraphicsContext, _ g: ChartGeometry) {
        let dotR = g.stringGap * 0.36

        // Frets, then strings (thicker for the low strings), then the nut.
        for f in 1...Self.fretsShown {
            let y = g.nutY + CGFloat(f) * g.fretGap
            c.stroke(line(CGPoint(x: g.x(0), y: y), CGPoint(x: g.x(5), y: y)), with: .color(Stage.glassBorder), lineWidth: 1)
        }
        for s in 0..<6 {
            c.stroke(line(CGPoint(x: g.x(s), y: g.nutY), CGPoint(x: g.x(s), y: g.bottom)), with: .color(Stage.subtleText), lineWidth: 1.7 - CGFloat(s) * 0.2)
        }
        let nutHeight: CGFloat = baseFret == 1 ? 3.5 : 1
        let nutLeft = min(g.x(0), g.x(5)) - 1
        c.fill(Path(CGRect(x: nutLeft, y: g.nutY - nutHeight + 0.5, width: abs(g.x(5) - g.x(0)) + 2, height: nutHeight)), with: .color(.white))
        if baseFret > 1 {
            // Centred above the nut: with no open strings that space is free (× marks sit on the strings themselves).
            c.draw(Text("\(baseFret)fr").font(.system(size: 11)).foregroundColor(Stage.subtleText), at: CGPoint(x: g.size.width / 2, y: g.openY))
        }

        // Barres: a dashed outline around the dots one finger holds flat. The dots stay, since every note still sounds.
        for barre in shape.barres {
            let fret = Int(barre.fret)
            guard fret >= baseFret, fret < baseFret + Self.fretsShown else { continue }
            let y = g.nutY + (CGFloat(fret - baseFret) + 0.5) * g.fretGap
            let a = g.x(Int(barre.firstString)), b = g.x(Int(barre.lastString))
            let half = dotR + 3
            let rect = CGRect(x: min(a, b) - half, y: y - half, width: abs(b - a) + half * 2, height: half * 2)
            c.stroke(Path(roundedRect: rect, cornerRadius: half), with: .color(.white.opacity(0.85)),
                     style: StrokeStyle(lineWidth: 1.5, dash: [4.5, 3]))
        }

        // Muted strings.
        for (s, fret) in shape.frets.ints.enumerated() where fret < 0 {
            c.draw(Text("×").font(.system(size: 15, weight: .bold)).foregroundColor(Stage.subtleText), at: CGPoint(x: g.x(s), y: g.openY))
        }
        // Open strings and fingered notes.
        for note in shape.notes {
            let string = Int(note.string), fret = Int(note.fret)
            let (colour, onColour) = Stage.colours(forLabel: note.label)
            if fret == 0 {
                let centre = CGPoint(x: g.x(string), y: g.openY)
                let r = dotR * 0.78
                c.fill(circle(centre, r), with: .color(Stage.backdropBottom))
                c.stroke(circle(centre, r), with: .color(colour), lineWidth: 2)
                c.draw(Text(note.label).font(.system(size: 10, weight: .bold)).foregroundColor(colour), at: centre)
                if ringed.contains(string) {
                    c.stroke(circle(centre, r + 4), with: .color(.white), style: StrokeStyle(lineWidth: 1.5, dash: [4, 3]))
                }
            } else {
                let centre = CGPoint(x: g.x(string), y: g.nutY + (CGFloat(fret - baseFret) + 0.5) * g.fretGap)
                c.fill(circle(centre, dotR), with: .color(colour))
                c.draw(Text(note.label).font(.system(size: 13, weight: .bold)).foregroundColor(onColour), at: centre)
                if ringed.contains(string) {
                    c.stroke(circle(centre, dotR + 3.5), with: .color(.white), style: StrokeStyle(lineWidth: 1.5, dash: [4, 3]))
                }
            }
        }

        // String names under the chart, so the mirroring is obvious.
        for s in 0..<6 {
            c.draw(Text(stringName(s)).font(.system(size: 11, weight: .bold)).foregroundColor(Stage.subtleText),
                   at: CGPoint(x: g.x(s), y: g.bottom + g.stringGap * 0.45))
        }
    }
}

/// Where things go on the chart. Laid out right-handed; `x` does the left-handed flip.
private struct ChartGeometry {
    let size: CGSize
    let leftHanded: Bool
    var stringGap: CGFloat { size.width / 6.8 }
    var left: CGFloat { stringGap * 1.1 }
    var openY: CGFloat { stringGap * 0.45 }
    var nutY: CGFloat { stringGap * 1.05 }
    var bottom: CGFloat { size.height - stringGap * 0.8 }
    var fretGap: CGFloat { (bottom - nutY) / 4 }

    /// The one place left-handed flipping happens.
    func x(_ string: Int) -> CGFloat {
        let rightHanded = left + CGFloat(string) * stringGap
        return leftHanded ? size.width - rightHanded : rightHanded
    }
}
