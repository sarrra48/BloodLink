package tn.tp.dev.notification.service;

import org.junit.jupiter.api.Test;
import tn.tp.dev.notification.model.NotificationCommand;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TemplateRendererTest {

    private final TemplateRenderer renderer = new TemplateRenderer();

    private NotificationCommand cmd(String template, Map<String, Object> params) {
        return new NotificationCommand("c1", template, 4L, "donor1@bloodlink.tn", "Sami", params, "2026-12-05T10:00:00Z");
    }

    @Test
    void urgentTemplateReplacesEveryPlaceholder() {
        var r = renderer.render(cmd("notify.donor.urgent", Map.of(
                "bloodType", "A_NEG", "hospitalName", "CHU Tunis", "city", "Tunis",
                "distanceKm", "5.0", "urgency", "CRITICAL",
                "deadline", "2026-12-05T16:00:00Z", "requestId", "1")));
        assertThat(r.subject()).contains("A\u2212").contains("CHU Tunis").doesNotContain("{");
        assertThat(r.text()).contains("Sami").contains("5.0 km").doesNotContain("{").doesNotContain("A_NEG");
    }

    @Test
    void bloodTypesAreShownAsPlusAndMinus() {
        var pos = renderer.render(cmd("notify.hospital.pledge", Map.of(
                "donorFirstName", "Ines", "bloodType", "O_POS", "requestId", "1",
                "unitsPledged", "1", "unitsNeeded", "3")));
        assertThat(pos.text()).contains("O+");
        assertThat(pos.text()).contains("1/3").doesNotContain("{");
    }

    @Test
    void everyTemplateRendersWithoutLeftoverPlaceholders() {
        Map<String, Map<String, Object>> samples = Map.of(
                "notify.donor.thanks", Map.of("hospitalName", "CHU Tunis", "donatedAt", "2026-12-05"),
                "notify.hospital.closed", Map.of("requestId", "1", "finalStatus", "FULFILLED", "unitsConfirmed", "2"),
                "notify.donor.eligible-again", Map.of("firstName", "Sami"),
                "notify.hospital.approved", Map.of("hospitalName", "Clinique Sfax"));
        samples.forEach((template, params) -> {
            var r = renderer.render(cmd(template, params));
            assertThat(r.subject()).doesNotContain("{");
            assertThat(r.text()).doesNotContain("{");
        });
    }

    @Test
    void unknownTemplateIsRejected() {
        assertThatThrownBy(() -> renderer.render(cmd("notify.unknown", Map.of())))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
