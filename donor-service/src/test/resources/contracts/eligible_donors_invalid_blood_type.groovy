import org.springframework.cloud.contract.spec.Contract

Contract.make {
    description "Case 3: invalid blood type gives 400 (only status is checked in the body)"
    request {
        method GET()
        urlPath('/api/donors/eligible') {
            queryParameters {
                parameter("bloodType", "XX")
                parameter("lat", "36.8065")
                parameter("lng", "10.1815")
                parameter("radiusKm", "20")
            }
        }
    }
    response {
        status BAD_REQUEST()
        headers { contentType applicationJson() }
        body(status: 400)
    }
}
