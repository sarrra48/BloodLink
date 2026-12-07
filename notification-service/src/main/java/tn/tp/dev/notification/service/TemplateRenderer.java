package tn.tp.dev.notification.service;

import org.springframework.stereotype.Component;
import tn.tp.dev.notification.model.NotificationCommand;

import java.util.HashMap;
import java.util.Map;

/** Subject + text per template (13.6). Placeholders look like {bloodType}. */
@Component
public class TemplateRenderer {

    public record Rendered(String subject, String text) {}

    private record Template(String subject, String text) {}

    private static final Map<String, Template> TEMPLATES = Map.of(
            "notify.donor.urgent", new Template(
                    "Urgent: {bloodType} blood needed at {hospitalName}",
                    "Hello {recipientName},\n\n{hospitalName} ({city}) urgently needs {bloodType} blood "
                            + "(urgency: {urgency}). You are about {distanceKm} km away.\n"
                            + "Deadline: {deadline}\n\nOpen BloodLink and pledge to donate (request #{requestId})."),
            "notify.donor.thanks", new Template(
                    "Thank you for your donation at {hospitalName}",
                    "Hello {recipientName},\n\nThank you! {hospitalName} confirmed your donation on {donatedAt}.\n"
                            + "You will be able to donate again after your cooldown period."),
            "notify.hospital.pledge", new Template(
                    "New pledge for request #{requestId}",
                    "Hello {recipientName},\n\n{donorFirstName} ({bloodType}) pledged to donate for request "
                            + "#{requestId}.\nProgress: {unitsPledged}/{unitsNeeded} units pledged."),
            "notify.hospital.closed", new Template(
                    "Request #{requestId} is {finalStatus}",
                    "Hello {recipientName},\n\nYour request #{requestId} is now closed with status {finalStatus}.\n"
                            + "Confirmed units: {unitsConfirmed}."),
            "notify.donor.eligible-again", new Template(
                    "You can donate blood again",
                    "Hello {firstName},\n\nYour cooldown period is over: you can donate blood again.\n"
                            + "Thank you for saving lives!"),
            "notify.hospital.approved", new Template(
                    "Your BloodLink account is approved",
                    "Hello {hospitalName},\n\nYour hospital account has been approved. "
                            + "You can now publish urgent blood needs.")
    );

    public boolean supports(String template) {
        return TEMPLATES.containsKey(template);
    }

    public Rendered render(NotificationCommand cmd) {
        Template t = TEMPLATES.get(cmd.template());
        if (t == null) {
            throw new IllegalArgumentException("Unknown template: " + cmd.template());
        }
        Map<String, String> values = new HashMap<>();
        if (cmd.params() != null) {
            cmd.params().forEach((k, v) -> values.put(k, format(k, v)));
        }
        values.putIfAbsent("recipientName", cmd.recipientName() == null ? "" : cmd.recipientName());
        return new Rendered(fill(t.subject(), values), fill(t.text(), values));
    }

    private static String fill(String text, Map<String, String> values) {
        String result = text;
        for (Map.Entry<String, String> e : values.entrySet()) {
            result = result.replace("{" + e.getKey() + "}", e.getValue());
        }
        return result;
    }

    /** Blood types are shown as A+, O− in the text (never A_POS). */
    private static String format(String key, Object value) {
        String s = value == null ? "" : String.valueOf(value);
        if ("bloodType".equals(key)) {
            return s.replace("_POS", "+").replace("_NEG", "\u2212");
        }
        return s;
    }
}
