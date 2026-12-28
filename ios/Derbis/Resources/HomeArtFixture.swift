import UIKit

enum HomeArtFixture {
    static func image(named name: String) -> UIImage? {
        if name == "AppLogo" {
            if let img = UIImage(named: "AppLogo") {
                return img
            }
            if let url = Bundle.main.url(forResource: "AppLogo", withExtension: "png"),
               let img = UIImage(contentsOfFile: url.path) {
                return img
            }
            if let documents = FileManager.default.urls(for: .documentDirectory, in: .userDomainMask).first {
                let pathPng = documents.appendingPathComponent("AppLogo.png").path
                if let img = UIImage(contentsOfFile: pathPng) {
                    return img
                }
            }
            return nil
        }

        // 1. Try Bundle resource
        if let url = Bundle.main.url(forResource: name, withExtension: "jpg") ?? Bundle.main.url(forResource: name, withExtension: "png"),
           let img = UIImage(contentsOfFile: url.path) {
            return img
        }

        // 2. Try Documents directory (populated in simulator container)
        if let documents = FileManager.default.urls(for: .documentDirectory, in: .userDomainMask).first {
            let pathJpg = documents.appendingPathComponent("\(name).jpg").path
            if let img = UIImage(contentsOfFile: pathJpg) {
                return img
            }
            let pathPng = documents.appendingPathComponent("\(name).png").path
            if let img = UIImage(contentsOfFile: pathPng) {
                return img
            }
        }

        // 3. Fallback to fictional album art fixture
        return AuditArtFixture.image
    }
}
