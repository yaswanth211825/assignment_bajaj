package com.example.assignment;

import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class HiringService {
    private final RestTemplate restTemplate;

    // Minimal editable inputs
    private static final String NAME = "Yaswanth Bopparaju";
    private static final String REG_NO = "22BCE20211"; // last two digits = 11 (odd)
    private static final String EMAIL = "yaswanthbopparaju@gmail.com"; // user-provided email

    private static final String GENERATE_URL = "https://bfhldapigw.healthrx.co.in/hiring/generateWebhook/JAVA";

    public HiringService(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    public void startProcess() {
        try {
            System.out.println("[Step 1] Generating webhook...");
            Map<String, Object> req = new LinkedHashMap<>();
            req.put("name", NAME);
            req.put("regNo", REG_NO);
            req.put("email", EMAIL);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(req, headers);

            @SuppressWarnings("unchecked")
            Map<String, Object> resp = restTemplate.postForObject(GENERATE_URL, entity, Map.class);
            if (resp == null) throw new RuntimeException("Empty response from generateWebhook");
            System.out.println("Response: " + resp);

            String webhookUrl = firstNonNull(resp, "webhook", "webhookUrl", "testWebhook", "testWebhookUrl");
            String accessToken = firstNonNull(resp, "accessToken", "token", "jwt");
            if (webhookUrl == null || accessToken == null) {
                throw new RuntimeException("Missing webhook or accessToken in response");
            }

            System.out.println("[Step 2] Picking SQL based on regNo parity...");
            String finalQuery = chooseSqlByRegNo(REG_NO);
            System.out.println("Chosen SQL: " + finalQuery);

            System.out.println("[Step 3] Posting solution to webhook...");
            postSolution(webhookUrl, accessToken, finalQuery);
            System.out.println("Done.");
        } catch (Exception e) {
            System.err.println("Error in hiring flow: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private String chooseSqlByRegNo(String reg) {
        // Decide Odd/Even using last two digits
        String digits = reg.replaceAll("[^0-9]", "");
        if (digits.length() < 2) return "SELECT 1;"; // fallback minimal
        int lastTwo = Integer.parseInt(digits.substring(digits.length() - 2));
        boolean isOdd = (lastTwo % 2) == 1;

        String QUESTION1_SQL = """
                SELECT
                  MAX(p.AMOUNT) AS SALARY,
                  e.FIRST_NAME || ' ' || e.LAST_NAME AS NAME,
                  STRFTIME('%Y', 'now') - STRFTIME('%Y', e.DOB) - (STRFTIME('%m%d', 'now') < STRFTIME('%m%d', e.DOB)) AS AGE,
                  d.DEPARTMENT_NAME
                FROM
                  PAYMENTS AS p
                JOIN
                  EMPLOYEE AS e
                  ON p.EMP_ID = e.EMP_ID
                JOIN
                  DEPARTMENT AS d
                  ON e.DEPARTMENT = d.DEPARTMENT_ID
                WHERE
                  STRFTIME('%d', p.PAYMENT_TIME) != '01'
                GROUP BY
                  NAME,
                  AGE,
                  DEPARTMENT_NAME
                ORDER BY
                  SALARY DESC
                LIMIT 1;
                """;
        String QUESTION2_SQL = "SELECT 2;"; // Even case placeholder

        if (isOdd) {
            System.out.println("RegNo last-two is odd -> Use Question 1");
            return QUESTION1_SQL;
        } else {
            System.out.println("RegNo last-two is even -> Use Question 2");
            return QUESTION2_SQL;
        }
    }

    private void postSolution(String webhookUrl, String accessToken, String finalQuery) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("Authorization", accessToken); // JWT as-is per instruction

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("finalQuery", finalQuery);

        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);
        @SuppressWarnings("unchecked")
        Map<String, Object> response = restTemplate.postForObject(webhookUrl, entity, Map.class);
        System.out.println("Webhook response: " + response);
    }

    private String firstNonNull(Map<String, Object> map, String... keys) {
        for (String k : keys) {
            Object v = map.get(k);
            if (v instanceof String s && !s.isBlank()) return s;
        }
        return null;
    }
}
