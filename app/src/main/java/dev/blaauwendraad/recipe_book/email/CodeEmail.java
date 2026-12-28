package dev.blaauwendraad.recipe_book.email;

import dev.blaauwendraad.recipe_book.service.model.Language;
import java.time.Duration;
import java.util.Locale;

/** Writes the emails that contain a code. */
public final class CodeEmail {
    /* Mail apps ignore most stylesheets and modern layout, hence the tables and inline styles. */
    private static final String HTML = """
            <!doctype html>
            <html lang="%s">
            <head>
            <meta charset="utf-8">
            <meta name="viewport" content="width=device-width">
            <meta name="color-scheme" content="light">
            <meta name="format-detection" content="telephone=no">
            <title>%s</title>
            </head>
            <body style="margin:0;padding:0;background-color:#eff3f0">
            <table role="presentation" width="100%%" cellpadding="0" cellspacing="0" border="0" style="background-color:#eff3f0">
            <tr><td align="center" style="padding:32px 16px">
            <table role="presentation" width="100%%" cellpadding="0" cellspacing="0" border="0" style="max-width:440px;background-color:#ffffff;border:1px solid #dfe6e1;border-radius:12px">
            <tr><td align="center" style="padding:36px 24px;font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,Helvetica,Arial,sans-serif;color:#15211b">
            <h1 style="margin:0 0 12px;font-size:24px;line-height:32px;font-weight:700">%s</h1>
            <p style="margin:0 0 24px;font-size:16px;line-height:24px">%s</p>
            <table role="presentation" cellpadding="0" cellspacing="0" border="0">
            <tr><td align="center" style="padding:18px 20px 18px 28px;background-color:#dcefe4;border-radius:12px;font-size:36px;line-height:40px;font-weight:700;letter-spacing:8px;white-space:nowrap;color:#07502b">%s</td></tr>
            </table>
            <p style="margin:24px 0 0;font-size:14px;line-height:22px;color:#526058">%s</p>
            </td></tr>
            </table>
            </td></tr>
            </table>
            </body>
            </html>
            """;

    private CodeEmail() {}

    /** The subject contains the code, so that it can be read in a notification. */
    public static EmailMessage create(CodePurpose purpose, Language language, String code, Duration validity) {
        Texts texts = switch (language) {
            case NL -> dutchTexts(purpose);
            case EN -> englishTexts(purpose);
        };
        String subject = texts.subject().formatted(code);
        String explanation = texts.explanation().formatted(validity.toMinutes());
        String text = """
                %s

                %s

                %s

                %s
                """.formatted(texts.heading(), texts.instruction(), code, explanation);
        String html = HTML.formatted(
                language.name().toLowerCase(Locale.ROOT),
                subject,
                keepTogether(texts.heading()),
                keepTogether(texts.instruction()),
                code,
                keepTogether(explanation));
        return new EmailMessage(subject, text, html);
    }

    /** Prevents that a line ends with "e-". */
    private static String keepTogether(String text) {
        return text.replace("e-mail", "e&#8209;mail");
    }

    private static Texts dutchTexts(CodePurpose purpose) {
        String subject = "%s is je code voor SnapChef";
        String explanation =
                "De code is %d minuten geldig. Heb je deze niet aangevraagd? Dan kun je deze e-mail negeren.";
        return switch (purpose) {
            case CONFIRM_REGISTRATION ->
                new Texts(subject, "Welkom bij SnapChef", "Vul deze code in om je account te bevestigen.", explanation);
            case CONFIRM_NEW_EMAIL_ADDRESS ->
                new Texts(
                        subject,
                        "Bevestig je e-mailadres",
                        "Vul deze code in om dit e-mailadres te gebruiken.",
                        explanation);
            case RESET_PASSWORD ->
                new Texts(
                        "%s is je code voor een nieuw wachtwoord",
                        "Kies een nieuw wachtwoord",
                        "Vul deze code in bij SnapChef om een nieuw wachtwoord te kiezen.",
                        "De code is %d minuten geldig. Heb je deze niet aangevraagd? Dan kun je deze e-mail negeren en blijft je wachtwoord hetzelfde.");
        };
    }

    private static Texts englishTexts(CodePurpose purpose) {
        String subject = "%s is your SnapChef code";
        String explanation = "The code is valid for %d minutes. If you did not request it, you can ignore this e-mail.";
        return switch (purpose) {
            case CONFIRM_REGISTRATION ->
                new Texts(subject, "Welcome to SnapChef", "Enter this code to confirm your account.", explanation);
            case CONFIRM_NEW_EMAIL_ADDRESS ->
                new Texts(
                        subject,
                        "Confirm your e-mail address",
                        "Enter this code to use this e-mail address.",
                        explanation);
            case RESET_PASSWORD ->
                new Texts(
                        "%s is your code for a new password",
                        "Choose a new password",
                        "Enter this code in SnapChef to choose a new password.",
                        "The code is valid for %d minutes. If you did not request it, you can ignore this e-mail and your password stays the same.");
        };
    }

    /** The subject has a placeholder for the code, and the explanation one for the number of minutes. */
    private record Texts(String subject, String heading, String instruction, String explanation) {}
}
