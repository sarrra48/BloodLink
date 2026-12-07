import org.springframework.cloud.contract.spec.Contract

Contract.make {
    description "Case 1: A_NEG within 50 km returns Sami then Ines"
    request {
        method GET()
        urlPath('/api/donors/eligible') {
            queryParameters {
                parameter("bloodType", "A_NEG")
                parameter("lat", "36.8065")
                parameter("lng", "10.1815")
                parameter("radiusKm", "50")
            }
        }
    }
    response {
        status OK()
        headers { contentType applicationJson() }
        body([
                [donorId: 4, firstName: 'Sami', email: 'donor1@bloodlink.tn', bloodType: 'A_NEG', distanceKm: 5.0],
                [donorId: 5, firstName: 'Ines', email: 'donor2@bloodlink.tn', bloodType: 'O_NEG', distanceKm: 29.9]
        ])
    }
}
