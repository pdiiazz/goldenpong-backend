package es.goldenpong.goldenpong.controllers;

import es.goldenpong.goldenpong.services.StandingsService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;

// REST Controller for the CSV standings
@RestController
@RequestMapping("/api/standings")
public class StandingsController {

    private static final MediaType CSV = MediaType.parseMediaType("text/csv;charset=UTF-8");

    private final StandingsService service;

    public StandingsController(StandingsService service) {
        this.service = service;
    }

    // Standings by total points
    @GetMapping("/points")
    public ResponseEntity<byte[]> points() {
        return download("standings-points.csv", service.pointsCsv());
    }

    // Standings by games won
    @GetMapping("/wins")
    public ResponseEntity<byte[]> wins() {
        return download("standings-wins.csv", service.winsCsv());
    }

    // CSV is always UTF-8 without BOM and is downloaded as an attachment
    private ResponseEntity<byte[]> download(String filename, String csv) {
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(filename)
                .build();

        return ResponseEntity.ok()
                .contentType(CSV)
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .body(csv.getBytes(StandardCharsets.UTF_8));
    }
}
