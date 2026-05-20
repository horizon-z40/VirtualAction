import Foundation

enum TapClientError: LocalizedError {
    case missingHost
    case missingToken
    case invalidResponse
    case httpStatus(Int, String)

    var errorDescription: String? {
        switch self {
        case .missingHost:
            return "Phone host is not configured"
        case .missingToken:
            return "Token is not configured"
        case .invalidResponse:
            return "Invalid response from Android"
        case let .httpStatus(status, body):
            if body.isEmpty {
                return "Android returned HTTP \(status)"
            }
            return "Android returned HTTP \(status): \(body.truncatedForStatus)"
        }
    }
}

final class TapClient {
    private let config: AppConfigSnapshot

    init(config: AppConfigSnapshot) {
        self.config = config
    }

    func tap(completion: @escaping (Result<String, Error>) -> Void) {
        guard !config.token.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty else {
            completion(.failure(TapClientError.missingToken))
            return
        }
        guard let url = config.endpoint(path: "/tap") else {
            completion(.failure(TapClientError.missingHost))
            return
        }

        var request = URLRequest(url: url)
        request.httpMethod = "POST"
        request.setValue("application/json", forHTTPHeaderField: "Content-Type")
        request.setValue("Bearer \(config.token)", forHTTPHeaderField: "Authorization")
        request.timeoutInterval = 3
        request.httpBody = try? JSONSerialization.data(withJSONObject: [
            "x": config.x,
            "y": config.y,
            "durationMs": config.durationMs
        ])

        send(request: request, completion: completion)
    }

    func health(completion: @escaping (Result<String, Error>) -> Void) {
        guard let url = config.endpoint(path: "/health") else {
            completion(.failure(TapClientError.missingHost))
            return
        }
        var request = URLRequest(url: url)
        request.httpMethod = "GET"
        request.timeoutInterval = 3
        send(request: request, completion: completion)
    }

    private func send(request: URLRequest, completion: @escaping (Result<String, Error>) -> Void) {
        URLSession.shared.dataTask(with: request) { data, response, error in
            if let error {
                completion(.failure(error))
                return
            }
            guard let httpResponse = response as? HTTPURLResponse else {
                completion(.failure(TapClientError.invalidResponse))
                return
            }
            let body = data.flatMap { String(data: $0, encoding: .utf8) } ?? ""
            if (200..<300).contains(httpResponse.statusCode) {
                completion(.success(body))
            } else {
                completion(.failure(TapClientError.httpStatus(httpResponse.statusCode, body)))
            }
        }.resume()
    }
}

private extension String {
    var truncatedForStatus: String {
        if count <= 220 { return self }
        return "\(prefix(217))..."
    }
}
