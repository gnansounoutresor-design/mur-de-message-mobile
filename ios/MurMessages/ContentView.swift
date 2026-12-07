import SwiftUI
import WebKit

private let murURL = URL(string: "https://mur-message.vercel.app/")!

struct ContentView: View {
    @State private var currentURL = murURL
    @State private var reloadID = UUID()

    var body: some View {
        ZStack(alignment: .bottomTrailing) {
            MurWebView(url: currentURL, reloadID: reloadID) { url in
                currentURL = url
            }
                .ignoresSafeArea()

            HStack(spacing: 10) {
                Button {
                    reloadID = UUID()
                } label: {
                    Image(systemName: "arrow.clockwise")
                        .frame(width: 42, height: 42)
                }
                .accessibilityLabel("Actualiser le mur")

                ShareLink(item: currentURL) {
                    Image(systemName: "square.and.arrow.up")
                        .frame(width: 42, height: 42)
                }
                .accessibilityLabel("Partager le mur")
            }
            .font(.system(size: 18, weight: .semibold))
            .foregroundStyle(.white)
            .background(Color(red: 0.42, green: 0.29, blue: 0.19), in: Capsule())
            .padding(.trailing, 18)
            .padding(.bottom, 18)
        }
        .onOpenURL { url in
            guard url.scheme == "https", url.host == "mur-message.vercel.app" else { return }
            currentURL = url
            reloadID = UUID()
        }
    }
}

private struct MurWebView: UIViewRepresentable {
    let url: URL
    let reloadID: UUID
    let onURLChange: (URL) -> Void

    func makeCoordinator() -> Coordinator { Coordinator(onURLChange: onURLChange) }

    func makeUIView(context: Context) -> WKWebView {
        let configuration = WKWebViewConfiguration()
        configuration.websiteDataStore = .default()
        let webView = WKWebView(frame: .zero, configuration: configuration)
        webView.navigationDelegate = context.coordinator
        webView.allowsBackForwardNavigationGestures = true
        webView.scrollView.contentInsetAdjustmentBehavior = .never
        webView.load(URLRequest(url: url, cachePolicy: .reloadRevalidatingCacheData))
        return webView
    }

    func updateUIView(_ webView: WKWebView, context: Context) {
        guard context.coordinator.lastReloadID != reloadID else { return }
        context.coordinator.lastReloadID = reloadID
        webView.load(URLRequest(url: url, cachePolicy: .reloadRevalidatingCacheData))
    }

    final class Coordinator: NSObject, WKNavigationDelegate {
        var lastReloadID: UUID?
        let onURLChange: (URL) -> Void

        init(onURLChange: @escaping (URL) -> Void) {
            self.onURLChange = onURLChange
        }

        func webView(_ webView: WKWebView, didFinish navigation: WKNavigation!) {
            if let url = webView.url { onURLChange(url) }
        }

        func webView(_ webView: WKWebView, decidePolicyFor navigationAction: WKNavigationAction, decisionHandler: @escaping (WKNavigationActionPolicy) -> Void) {
            guard let url = navigationAction.request.url,
                  url.scheme == "https",
                  url.host == "mur-message.vercel.app" else {
                decisionHandler(.cancel)
                return
            }
            decisionHandler(.allow)
        }
    }
}
