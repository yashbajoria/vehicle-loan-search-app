package com.example.loansearch.controller;

import com.example.loansearch.model.SearchRequest;
import com.example.loansearch.model.SearchResult;
import com.example.loansearch.service.PdfSearchService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.util.HashMap;

import jakarta.servlet.http.HttpServletResponse;
import java.io.File;
import java.io.FileInputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;


@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class SearchController {

    @Autowired
    private PdfSearchService pdfSearchService;

    @PostMapping("/search")
    public ResponseEntity<?> searchPdfs(@RequestBody SearchRequest request) {
        try {
            List<SearchResult> results = pdfSearchService.searchInPdfs(
                    request.getSearchTerm(),
                    request.getFolderPath()
            );
            return ResponseEntity.ok(results);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Error: " + e.getMessage());
        }
    }

    @GetMapping("/folder-stats")
    public ResponseEntity<Map<String, Object>> getFolderStats(
            @RequestParam(required = false) String folderPath) {
        try {
            Map<String, Object> stats = pdfSearchService.getFolderStatistics(folderPath);
            return ResponseEntity.ok(stats);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        return ResponseEntity.ok(Map.of("status", "healthy", "service", "Vehicle Loan Search API"));
    }

    @GetMapping("/open-pdf")
    public void openPdf(@RequestParam String filePath, HttpServletResponse response) {
        try {
            File file = new File(filePath);

            if (!file.exists() || !file.getName().toLowerCase().endsWith(".pdf")) {
                response.setStatus(HttpServletResponse.SC_NOT_FOUND);
                return;
            }

            // Set response headers
            response.setContentType("application/pdf");
            response.setHeader("Content-Disposition", "inline; filename=\"" + file.getName() + "\"");
            response.setHeader("Cache-Control", "no-cache");

            // Stream the file
            try (FileInputStream fis = new FileInputStream(file);
                 OutputStream os = response.getOutputStream()) {

                byte[] buffer = new byte[4096];
                int bytesRead;
                while ((bytesRead = fis.read(buffer)) != -1) {
                    os.write(buffer, 0, bytesRead);
                }
                os.flush();
            }

        } catch (Exception e) {
            System.err.println("Error serving PDF: " + e.getMessage());
            response.setStatus(HttpServletResponse.SC_NOT_FOUND);
        }
    }

    @GetMapping("/download-pdf")
    public ResponseEntity<byte[]> downloadPdf(@RequestParam String filePath) {
        try {
            File file = new File(filePath);

            if (!file.exists() || !file.getName().toLowerCase().endsWith(".pdf")) {
                return ResponseEntity.notFound().build();
            }

            // Read file as bytes
            byte[] pdfBytes = Files.readAllBytes(file.toPath());

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            headers.setContentDisposition(ContentDisposition.attachment().filename(file.getName()).build());

            return ResponseEntity.ok()
                    .headers(headers)
                    .body(pdfBytes);

        } catch (Exception e) {
            System.err.println("Error downloading PDF: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @PostMapping("/upload-folder")
    public ResponseEntity<Map<String, Object>> uploadFolder(@RequestParam("files") MultipartFile[] files) {
        try {
            String uploadPath = System.getProperty("java.io.tmpdir") + File.separator + "uploaded-loan";
            File uploadDir = new File(uploadPath);

            // Clean and recreate upload directory
            if (uploadDir.exists()) {
                deleteDirectory(uploadDir);
            }
            uploadDir.mkdirs();

            int uploadedCount = 0;
            Map<String, Integer> bankStats = new HashMap<>();

            // Process uploaded files
            for (MultipartFile file : files) {
                if (file.getOriginalFilename() != null && file.getOriginalFilename().toLowerCase().endsWith(".pdf")) {
                    String originalPath = file.getOriginalFilename();

                    // Extract bank name from file path
                    String bankName = "General";
                    String fileName = originalPath;

                    if (originalPath.contains("/")) {
                        String[] pathParts = originalPath.split("/");
                        if (pathParts.length > 1) {
                            bankName = pathParts[pathParts.length - 2]; // Second last part is bank name
                            fileName = pathParts[pathParts.length - 1];  // Last part is file name
                        }
                    }

                    // Create bank folder
                    File bankDir = new File(uploadPath, bankName);
                    bankDir.mkdirs();

                    // Save file
                    File destination = new File(bankDir, fileName);
                    file.transferTo(destination);

                    uploadedCount++;
                    bankStats.put(bankName, bankStats.getOrDefault(bankName, 0) + 1);
                }
            }

            Map<String, Object> response = new HashMap<>();
            response.put("message", "Files uploaded successfully");
            response.put("uploadedCount", uploadedCount);
            response.put("uploadPath", uploadPath);
            response.put("bankStats", bankStats);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Upload failed: " + e.getMessage()));
        }
    }

    @PostMapping("/clear-uploads")
    public ResponseEntity<Map<String, String>> clearUploads() {
        try {
            String uploadPath = System.getProperty("java.io.tmpdir") + File.separator + "uploaded-loan";
            File uploadDir = new File(uploadPath);

            if (uploadDir.exists()) {
                deleteDirectory(uploadDir);
            }

            return ResponseEntity.ok(Map.of("message", "Uploaded files cleared successfully"));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to clear uploads: " + e.getMessage()));
        }
    }

    private void deleteDirectory(File directory) {
        File[] files = directory.listFiles();
        if (files != null) {
            for (File file : files) {
                if (file.isDirectory()) {
                    deleteDirectory(file);
                } else {
                    file.delete();
                }
            }
        }
        directory.delete();
    }
}
