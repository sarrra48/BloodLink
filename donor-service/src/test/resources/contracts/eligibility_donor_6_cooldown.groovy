import org.springframework.cloud.contract.spec.Contract

Contract.make {
    description "Case 5: donor 6 (Karim) is in COOLDOWN"
    request {
        method GET()
        urlPath('/api/donors/6/eligibility')
    }
    response {
        status OK()
        headers { contentType applicationJson() }
        body(
                donorId: 6,
                firstName: 'Karim',
                email: 'donor3@bloodlink.tn',
                bloodType: 'A_NEG',
                eligible: false,
                reasons: ['COOLDOWN'],
                nextEligibleDate: '2027-03-01'
        )
    }
}
