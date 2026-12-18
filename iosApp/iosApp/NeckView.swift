import SwiftUI

/// A dot on the neck. [ghost] draws a dashed empty ring instead, for "this is where it would be".
struct NeckDot {
    let string: Int
    let fret: Int
    let label: String
    let colour: Color
    var textColour: Color = .white
    var ghost: Bool = false
}

/// A curved arrow along one string, labelled with a distance such as "4 frets".
struct NeckArc {
    let string: Int
    let from: Int
    let to: Int
    let label: String
}

/// A dashed line between two spots on different strings, to show they're the same note.
struct NeckLink {
    let fromString: Int
    let fromFret: Int
    let toString: Int
    let toFret: Int
}

/// A stretch of guitar neck seen from above, used in the lessons. Strings are low E first (0) to high e (5),
/// drawn with the highest string at the top, the way you see them looking down at the guitar.
///
/// Right-handed: the nut is on the left and "toward the body" is to the right.
/// Left-handed: everything is mirrored, nut on the right. It's laid out right-handed and flipped in one
/// place, `NeckGeometry.x`. That's also why the lessons say "toward the body" or "toward the nut", never left or right.
///
/// The same drawing as NeckView.kt in the Compose app.
struct NeckView: View {
    /// Which strings to show, low first, e.g. [0] for just the low E, or 0...5 for all six.
    let strings: [Int]
    let frets: Int
    let dots: [NeckDot]
    let leftHanded: Bool
    var arcs: [NeckArc] = []
    var links: [NeckLink] = []
    /// (string, fret) when a spot is tapped. Fret 0 is the open string, just past the nut.
    var onTap: ((Int, Int) -> Void)? = nil

    /// Room for arcs above, a row per string, and fret numbers below.
    private var height: CGFloat { (arcs.isEmpty ? 18 : 44) + CGFloat(30 * (strings.count - 1)) + 34 }

    var body: some View {
        GeometryReader { proxy in
            Canvas { context, size in paint(&context, geometry(size)) }
                .contentShape(Rectangle())
                .onTapGesture { point in tapped(at: point, geometry(proxy.size)) }
        }
        .frame(height: height)
        .accessibilityElement()
        .accessibilityLabel("Guitar neck, \(strings.count) strings, frets 0 to \(frets)" + (leftHanded ? ", left-handed" : ""))
    }

    private func geometry(_ size: CGSize) -> NeckGeometry {
        NeckGeometry(size: size, rows: strings.count, frets: frets, leftHanded: leftHanded, hasArcs: !arcs.isEmpty)
    }

    private func tapped(at point: CGPoint, _ g: NeckGeometry) {
        guard let onTap else { return }
        let row = g.rowGap > 0 ? Int(((point.y - g.top) / g.rowGap + 0.5).rounded(.down)) : 0
        let clamped = min(max(row, 0), strings.count - 1)
        onTap(strings[strings.count - 1 - clamped], g.fretAt(point.x))
    }

    private func y(_ string: Int, _ g: NeckGeometry) -> CGFloat {
        let row = strings.count - 1 - (strings.firstIndex(of: string) ?? 0)
        return g.top + CGFloat(row) * g.rowGap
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

    private func paint(_ c: inout GraphicsContext, _ g: NeckGeometry) {
        // Inlay dots, frets, strings, nut.
        let midY = g.top + CGFloat(strings.count - 1) * g.rowGap / 2
        if strings.count > 1 {
            for f in [3, 5, 7, 9, 12, 15] where f <= frets {
                c.fill(circle(CGPoint(x: g.fretCentre(f), y: midY), 2.5), with: .color(Stage.faint))
            }
        }
        for f in stride(from: 1, through: frets, by: 1) {
            c.stroke(line(CGPoint(x: g.fretLine(f), y: g.top - 6), CGPoint(x: g.fretLine(f), y: g.bottom + 6)), with: .color(Stage.glassBorder), lineWidth: 1)
        }
        for s in strings {
            let yy = y(s, g)
            c.stroke(line(CGPoint(x: g.x(0), y: yy), CGPoint(x: g.x(g.neckLength), y: yy)), with: .color(Stage.subtleText), lineWidth: 0.8 + CGFloat(5 - s) * 0.2)
            let name = Text(stringName(s)).font(.system(size: 11)).foregroundColor(Stage.subtleText)
            c.draw(name, at: CGPoint(x: leftHanded ? g.size.width - 2 : 2, y: yy), anchor: leftHanded ? .trailing : .leading)
        }
        c.stroke(line(CGPoint(x: g.fretLine(0), y: g.top - 8), CGPoint(x: g.fretLine(0), y: g.bottom + 8)), with: .color(.white), lineWidth: 3)

        // Fret numbers along the bottom.
        for f in [1, 3, 5, 7, 9, 12, 15] where f <= frets {
            c.draw(Text("\(f)").font(.system(size: 10)).foregroundColor(Stage.disabledText), at: CGPoint(x: g.fretCentre(f), y: g.bottom + 18))
        }

        for l in links {
            let path = line(CGPoint(x: g.fretCentre(l.fromFret), y: y(l.fromString, g)), CGPoint(x: g.fretCentre(l.toFret), y: y(l.toString, g)))
            c.stroke(path, with: .color(Stage.root), style: StrokeStyle(lineWidth: 1.5, dash: [5, 4]))
        }
        for a in arcs {
            let x1 = g.fretCentre(a.from), x2 = g.fretCentre(a.to), yy = y(a.string, g) - 15
            var path = Path()
            path.move(to: CGPoint(x: x1, y: yy))
            path.addQuadCurve(to: CGPoint(x: x2, y: yy), control: CGPoint(x: (x1 + x2) / 2, y: yy - 20))
            c.stroke(path, with: .color(Stage.root), lineWidth: 1.5)
            c.draw(Text(a.label).font(.system(size: 12, weight: .bold)).foregroundColor(Stage.root), at: CGPoint(x: (x1 + x2) / 2, y: yy - 22))
        }

        var r = g.fretWidth * 0.42
        if strings.count > 1 { r = min(r, g.rowGap * 0.48) }
        r = min(r, 13)
        for d in dots {
            let centre = CGPoint(x: g.fretCentre(d.fret), y: y(d.string, g))
            if d.ghost {
                c.stroke(circle(centre, r), with: .color(.white.opacity(0.6)), style: StrokeStyle(lineWidth: 1.5, dash: [3, 3]))
                continue
            }
            if d.fret == 0 {
                c.fill(circle(centre, r * 0.9), with: .color(Stage.backdropBottom))
                c.stroke(circle(centre, r * 0.9), with: .color(d.colour), lineWidth: 2)
            } else {
                c.fill(circle(centre, r), with: .color(d.colour))
            }
            if !d.label.isEmpty {
                let size: CGFloat = d.label.count > 2 ? 9 : 11
                c.draw(Text(d.label).font(.system(size: size, weight: .bold)).foregroundColor(d.fret == 0 ? d.colour : d.textColour), at: centre)
            }
        }
    }
}

/// Where things go. Positions are measured from the nut; `x` does the left-handed flip.
private struct NeckGeometry {
    let size: CGSize
    let frets: Int
    let leftHanded: Bool
    let nameSpace: CGFloat = 16
    let openSpace: CGFloat = 22
    let neckLength: CGFloat
    let fretWidth: CGFloat
    let top: CGFloat
    let rowGap: CGFloat
    let bottom: CGFloat

    init(size: CGSize, rows: Int, frets: Int, leftHanded: Bool, hasArcs: Bool) {
        self.size = size
        self.frets = frets
        self.leftHanded = leftHanded
        neckLength = size.width - 16 - 22 - 6
        fretWidth = neckLength / CGFloat(frets)
        top = hasArcs ? 44 : 18
        rowGap = rows > 1 ? (size.height - top - 34) / CGFloat(rows - 1) : 0
        bottom = top + rowGap * CGFloat(rows - 1)
    }

    /// Distance [d] from the nut, as an x on screen. The one place left-handed flipping happens.
    func x(_ d: CGFloat) -> CGFloat {
        let rightHanded = nameSpace + openSpace + d
        return leftHanded ? size.width - rightHanded : rightHanded
    }

    func fretLine(_ f: Int) -> CGFloat { x(CGFloat(f) * fretWidth) }

    func fretCentre(_ f: Int) -> CGFloat { f == 0 ? x(-openSpace / 2) : x((CGFloat(f) - 0.5) * fretWidth) }

    func fretAt(_ screenX: CGFloat) -> Int {
        let fromNut = leftHanded ? size.width - screenX - nameSpace - openSpace : screenX - nameSpace - openSpace
        if fromNut < 0 { return 0 }
        return min(max(Int(fromNut / fretWidth) + 1, 1), frets)
    }
}
