import org.springframework.cloud.contract.spec.Contract

Contract.make {
    description "Case 4: donor 4 (Sami) is eligible"
    request {
        method GET()
        urlPath('/api/donors/4/eligibility')
    }
    response {
        status OK()
        headers { contentType applicationJson() }
        body(
                donorId: 4,
                firstName: 'Sami',
                email: 'donor1@bloodlink.tn',
                bloodType: 'A_NEG',
                eligible: true,
                reasons: [],
                nextEligibleDate: null
        )
    }
}
