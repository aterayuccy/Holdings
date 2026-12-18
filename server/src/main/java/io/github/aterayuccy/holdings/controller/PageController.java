package io.github.aterayuccy.holdings.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@Controller
public class PageController {
    private final String verificationFile;

    public PageController(@Value("${GOOGLE_SITE_VERIFICATION_FILE:}") String verificationFile) {
        this.verificationFile = verificationFile;
    }

    @GetMapping({"/portfolio", "/portfolio/", "/guide", "/guide/"})
    public String applicationPage() {
        return "forward:/index.html";
    }

    // Only the exact filename provided by the site owner can verify this deployment.
    @GetMapping(value = "/{file:google[a-zA-Z0-9]+\\.html}", produces = MediaType.TEXT_HTML_VALUE)
    public ResponseEntity<String> verifyOwnership(@PathVariable String file) {
        if (!verificationFile.equals(file)) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body("google-site-verification: " + file);
    }
}
