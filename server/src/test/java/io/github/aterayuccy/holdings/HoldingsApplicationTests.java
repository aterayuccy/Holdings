package io.github.aterayuccy.holdings;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.hamcrest.Matchers.containsString;

@SpringBootTest
@AutoConfigureMockMvc
class HoldingsApplicationTests {
    @Autowired
    private MockMvc mvc;

    @Test
    void publicApiWorksWithoutLogin() throws Exception {
        mvc.perform(get("/api/health")).andExpect(status().isOk());
    }

    @Test
    void browserPolicyCoversPagesAndApiResponses() throws Exception {
        for (String path : new String[]{"/guide", "/portfolio", "/api/health", "/api/account", "/unknown-page"}) {
            mvc.perform(get(path))
                    .andExpect(header().string("Content-Security-Policy", containsString("script-src 'self';")))
                    .andExpect(header().string("Content-Security-Policy", containsString("frame-ancestors 'none'")))
                    .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                    .andExpect(header().string("X-Frame-Options", "DENY"))
                    .andExpect(header().string("Referrer-Policy", "no-referrer"));
        }
    }

    @Test
    void legacyStockEndpointsUseStablePublicErrorCodes() throws Exception {
        for (String path : new String[]{"/api/stocks/quote/invalid!", "/api/stocks/invalid!"}) {
            mvc.perform(get(path))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error").value("invalid_or_missing_symbol"));
        }
    }

    @Test
    void onlyKnownPagesForwardToAngular() throws Exception {
        for (String path : new String[]{"/portfolio", "/portfolio/", "/guide", "/guide/"}) {
            mvc.perform(get(path)).andExpect(status().isOk()).andExpect(forwardedUrl("/index.html"));
        }
        mvc.perform(get("/unknown-page")).andExpect(status().isNotFound());
        mvc.perform(get("/api/guide")).andExpect(status().isNotFound());
    }

    @Test
    void retiredRoutesRemainUnavailable() throws Exception {
        mvc.perform(post("/api/auth/login")).andExpect(status().isNotFound());
        mvc.perform(post("/api/auth/register")).andExpect(status().isNotFound());
        mvc.perform(get("/api/portfolio")).andExpect(status().isNotFound());
        mvc.perform(get("/api/admin/summary")).andExpect(status().isNotFound());
    }

	@Test
	void contextLoads() {
	}

}
