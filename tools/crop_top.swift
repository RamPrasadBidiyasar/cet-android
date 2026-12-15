// Crops a PNG to its top-left width x height pixels: crop_top <in.png> <out.png> <width> <height>
// (sips ignores --cropOffset on current macOS and always crops from the centre.)
import Foundation
import CoreGraphics
import ImageIO
import UniformTypeIdentifiers

let a = CommandLine.arguments
guard a.count == 5, let w = Int(a[3]), let h = Int(a[4]),
      let src = CGImageSourceCreateWithURL(URL(fileURLWithPath: a[1]) as CFURL, nil),
      let img = CGImageSourceCreateImageAtIndex(src, 0, nil),
      let cut = img.cropping(to: CGRect(x: 0, y: 0, width: min(w, img.width), height: min(h, img.height))),
      let dst = CGImageDestinationCreateWithURL(URL(fileURLWithPath: a[2]) as CFURL, UTType.png.identifier as CFString, 1, nil)
else {
    FileHandle.standardError.write("usage: crop_top in.png out.png width height\n".data(using: .utf8)!)
    exit(1)
}
CGImageDestinationAddImage(dst, cut, nil)
exit(CGImageDestinationFinalize(dst) ? 0 : 1)
