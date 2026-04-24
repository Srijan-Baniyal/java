import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class NewsBot extends ChatBot {

    private static final String NEWS_API_ENDPOINT = "https://api.spaceflightnewsapi.net/v4/articles/?limit=12";
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(10);
    private static final Pattern RESULTS_PATTERN = Pattern.compile("\"results\"\\s*:");
    private static final Pattern TITLE_PATTERN = Pattern.compile("\"title\"\\s*:\\s*\"((?:\\\\.|[^\"])*)\"");
    private static final Pattern SOURCE_PATTERN = Pattern.compile("\"news_site\"\\s*:\\s*\"((?:\\\\.|[^\"])*)\"");
    private static final Pattern SUMMARY_PATTERN = Pattern.compile("\"summary\"\\s*:\\s*\"((?:\\\\.|[^\"])*)\"");

    private final HttpClient client = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    public NewsBot() {
        super("NewsBot");
    }

    private String fetchNews(String topic) {
        String requestedTopic = (topic == null || topic.isBlank()) ? "General" : topic.trim();
        try {
            String response = fetchNewsFromEndpoint(requestedTopic);
            if (response != null) {
                return response;
            }

            if (!requestedTopic.equalsIgnoreCase("General")) {
                response = fetchNewsFromEndpoint("General");
                if (response != null) {
                    return response;
                }
            }

            return "I couldn't get headlines right now, but the news service is reachable again. Try another request in a moment.";
        } catch (Exception e) {
            return "I couldn't connect to the news service right now. Please try again in a moment.";
        }
    }

    private String fetchNewsFromEndpoint(String topic) {
        try {
            String apiUrl = NEWS_API_ENDPOINT;
            if (topic != null && !topic.isBlank() && !topic.equalsIgnoreCase("general")) {
                String encodedTopic = URLEncoder.encode(topic, StandardCharsets.UTF_8);
                apiUrl = NEWS_API_ENDPOINT + "&search=" + encodedTopic;
            }

            HttpRequest request = HttpRequest.newBuilder(URI.create(apiUrl))
                    .timeout(REQUEST_TIMEOUT)
                    .GET()
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 200) {
                String parsed = parseNewsFromJSON(response.body(), topic);
                if (parsed != null && !parsed.isBlank()) {
                    return parsed;
                }
                return null;
            }

            return null;
        } catch (Exception e) {
            return null;
        }
    }

    private String parseNewsFromJSON(String jsonBody, String topic) {
        try {
            Matcher resultsMatcher = RESULTS_PATTERN.matcher(jsonBody);
            if (!resultsMatcher.find()) {
                return "I couldn't find any articles in the API response.";
            }

            List<Headline> headlines = extractHeadlines(jsonBody, resultsMatcher.start());
            if (headlines.isEmpty()) {
                return "I couldn't find any articles in the API response.";
            }

            String topicLower = topic == null ? "" : topic.toLowerCase(Locale.ROOT).trim();
            String topicLabel = (topicLower.isBlank() || topicLower.equals("general")) ? "General" : topic;

            StringBuilder result = new StringBuilder();
            result.append("Top headlines for ").append(topicLabel).append(":\n");

            int foundCount = 0;
            for (int i = 0; i < headlines.size() && foundCount < 3; i++) {
                Headline headline = headlines.get(i);
                int nextIndex = nextStartIndex(headlines, i, jsonBody.length());
                String sourceName = extractField(jsonBody, SOURCE_PATTERN, headline.endIndex, nextIndex, "News Site");
                String summary = extractField(jsonBody, SUMMARY_PATTERN, headline.endIndex, nextIndex, "");

        boolean matchesTopic = topicLower.isBlank()
            || topicLower.equals("general")
            || headline.title.toLowerCase(Locale.ROOT).contains(topicLower)
            || summary.toLowerCase(Locale.ROOT).contains(topicLower)
            || sourceName.toLowerCase(Locale.ROOT).contains(topicLower);

                if (matchesTopic) {
                    appendHeadline(result, headline.title, sourceName);
                    foundCount++;
                }
            }

            if (foundCount == 0) {
                result.setLength(0);
                result.append("Top headlines for ").append(topicLabel).append(" (showing the latest available):\n");

                for (int i = 0; i < headlines.size() && i < 3; i++) {
                    Headline headline = headlines.get(i);
                    int nextIndex = nextStartIndex(headlines, i, jsonBody.length());
                    String sourceName = extractField(jsonBody, SOURCE_PATTERN, headline.endIndex, nextIndex, "News Site");
                    appendHeadline(result, headline.title, sourceName);
                }
            }

            return result.toString();
        } catch (Exception e) {
            return "I received data from the news service, but couldn't parse it cleanly.";
        }
    }

    private String extractTopic(String inputLower) {
        String s = inputLower.replaceAll("\\b(latest|headlines?|news|about|on|for|update)\\b", " ")
                .replaceAll("\\s+", " ")
                .trim();
        return s.isBlank() ? "General" : s;
    }

    private List<Headline> extractHeadlines(String jsonBody, int resultsStart) {
        List<Headline> headlines = new ArrayList<>();
        Matcher titleMatcher = TITLE_PATTERN.matcher(jsonBody);
        titleMatcher.region(resultsStart, jsonBody.length());

        while (titleMatcher.find()) {
            headlines.add(new Headline(titleMatcher.start(), titleMatcher.end(), unescapeJson(titleMatcher.group(1))));
        }

        return headlines;
    }

    private String extractField(String jsonBody, Pattern pattern, int startIndex, int endIndex, String defaultValue) {
        Matcher matcher = pattern.matcher(jsonBody);
        matcher.region(Math.min(startIndex, jsonBody.length()), Math.min(endIndex, jsonBody.length()));
        if (matcher.find()) {
            return unescapeJson(matcher.group(1));
        }
        return defaultValue;
    }

    private int nextStartIndex(List<Headline> headlines, int index, int fallback) {
        if (index + 1 < headlines.size()) {
            return headlines.get(index + 1).startIndex;
        }
        return fallback;
    }

    private void appendHeadline(StringBuilder result, String title, String sourceName) {
        result.append(" * ").append(title).append(" (Source: ").append(sourceName).append(")\n");
    }

    private String unescapeJson(String value) {
        StringBuilder builder = new StringBuilder();
        boolean escaping = false;

        for (int i = 0; i < value.length(); i++) {
            char current = value.charAt(i);
            if (escaping) {
                switch (current) {
                    case '"':
                        builder.append('"');
                        break;
                    case '\\':
                        builder.append('\\');
                        break;
                    case '/':
                        builder.append('/');
                        break;
                    case 'b':
                        builder.append('\b');
                        break;
                    case 'f':
                        builder.append('\f');
                        break;
                    case 'n':
                        builder.append('\n');
                        break;
                    case 'r':
                        builder.append('\r');
                        break;
                    case 't':
                        builder.append('\t');
                        break;
                    case 'u':
                        if (i + 4 < value.length()) {
                            String hex = value.substring(i + 1, i + 5);
                            try {
                                builder.append((char) Integer.parseInt(hex, 16));
                                i += 4;
                            } catch (NumberFormatException ex) {
                                builder.append('u').append(hex);
                                i += 4;
                            }
                        } else {
                            builder.append('u');
                        }
                        break;
                    default:
                        builder.append(current);
                        break;
                }
                escaping = false;
            } else if (current == '\\') {
                escaping = true;
            } else {
                builder.append(current);
            }
        }

        if (escaping) {
            builder.append('\\');
        }

        return builder.toString();
    }

    @Override
    public String getResponse(String input) {
        String topic = (input == null) ? "General" : extractTopic(input.toLowerCase(Locale.ROOT));
        return fetchNews(topic);
    }

    private static class Headline {
        private final int startIndex;
        private final int endIndex;
        private final String title;

        private Headline(int startIndex, int endIndex, String title) {
            this.startIndex = startIndex;
            this.endIndex = endIndex;
            this.title = title;
        }
    }
}
