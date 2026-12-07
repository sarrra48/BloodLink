import org.springframework.cloud.contract.spec.Contract

Contract.make {
    description "Case 2: A_NEG within 1 km returns an empty list"
    request {
        method GET()
        urlPath('/api/donors/eligible') {
            queryParameters {
                parameter("bloodType", "A_NEG")
                parameter("lat", "36.8065")
                parameter("lng", "10.1815")
                parameter("radiusKm", "1")
            }
        }
    }
    response {
        status OK()
        headers { contentType applicationJson() }
        body([])
    }
}
