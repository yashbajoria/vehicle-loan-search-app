package com.example.loansearch.service;

import com.example.loansearch.model.SearchResult;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class PdfSearchService {

    public List<SearchResult> searchInPdfs(String searchTerm, String folderPath) {
        List<SearchResult> results = new ArrayList<>();

        // Priority: Use provided path > Uploaded files > Desktop/Loan folder
        if (folderPath != null && !folderPath.trim().isEmpty()) {
            // Use provided folder path
        } else {
            // Check for uploaded files first
            String uploadPath = System.getProperty("java.io.tmpdir") + File.separator + "uploaded-loan";
            File uploadDir = new File(uploadPath);

            if (uploadDir.exists() && uploadDir.listFiles() != null && uploadDir.listFiles().length > 0) {
                folderPath = uploadPath;
            } else {
                // Fallback to Desktop/Loan folder
                String userHome = System.getProperty("user.home");
                folderPath = userHome + File.separator + "OneDrive" + File.separator + "Desktop" + File.separator + "Loan";
            }
        }

        File loanFolder = new File(folderPath);
        if (!loanFolder.exists() || !loanFolder.isDirectory()) {
            throw new RuntimeException("Loan folder not found at: " + folderPath);
        }

        // Recursively search through all bank folders
        searchInDirectory(loanFolder, searchTerm, results);

        // Sort results by match count (descending)
        results.sort((a, b) -> Integer.compare(b.getMatchCount(), a.getMatchCount()));

        return results;
    }

    private void searchInDirectory(File directory, String searchTerm, List<SearchResult> results) {
        File[] files = directory.listFiles();
        if (files == null) return;

        for (File file : files) {
            if (file.isDirectory()) {
                searchInDirectory(file, searchTerm, results);
            } else if (file.getName().toLowerCase().endsWith(".pdf")) {
                searchInPdf(file, searchTerm, results);
            }
        }
    }

    private void searchInPdf(File pdfFile, String searchTerm, List<SearchResult> results) {
        try (PDDocument document = PDDocument.load(pdfFile)) {
            PDFTextStripper stripper = new PDFTextStripper();
            String text = stripper.getText(document);

            // Create flexible search pattern (case-insensitive, partial matches)
            String regexPattern = createSearchPattern(searchTerm);
            Pattern pattern = Pattern.compile(regexPattern, Pattern.CASE_INSENSITIVE);
            Matcher matcher = pattern.matcher(text);

            int matchCount = 0;
            String firstMatchedText = null;

            // Count all matches but only capture the first occurrence
            while (matcher.find()) {
                matchCount++;

                // Only capture the context for the first match
                if (firstMatchedText == null) {
                    firstMatchedText = getContextAroundMatch(text, matcher.start(), matcher.end());
                }
            }

            if (matchCount > 0) {
                String bankName = getBankNameFromPath(pdfFile.getParent());
                SearchResult result = new SearchResult(
                        pdfFile.getName(),
                        pdfFile.getAbsolutePath(),
                        bankName,
                        firstMatchedText, // Only first occurrence context
                        matchCount        // Total count of all matches
                );
                results.add(result);
            }

        } catch (IOException e) {
            System.err.println("Error reading PDF: " + pdfFile.getName() + " - " + e.getMessage());
        }
    }


    private String createSearchPattern(String searchTerm) {
        // Handle different search scenarios
        if (searchTerm.matches("\\d{4}")) {
            // If it's 4 digits, search for vehicle registration pattern
            return ".*" + searchTerm + ".*";
        } else if (searchTerm.matches("[A-Z]{2}\\d{2}[A-Z]{1,2}\\d{4}")) {
            // Full vehicle registration number
            return searchTerm.replaceAll("(.)", "$1\\\\s*");
        } else {
            // General search with word boundaries and partial matching
            return "\\b" + Pattern.quote(searchTerm) + "\\b|" + Pattern.quote(searchTerm);
        }
    }

    private String getContextAroundMatch(String text, int start, int end) {
        int contextStart = Math.max(0, start - 50);
        int contextEnd = Math.min(text.length(), end + 50);

        String snippet = text.substring(contextStart, contextEnd).trim();

        // Highlight the matched term
        String matchedTerm = text.substring(start, end);
        snippet = snippet.replace(matchedTerm, "**" + matchedTerm + "**");

        return snippet;
    }

    private String getBankNameFromPath(String path) {
        String[] pathParts = path.split(Pattern.quote(File.separator));
        for (int i = pathParts.length - 1; i >= 0; i--) {
            String part = pathParts[i];
            if (!part.equals("Loan") && !part.isEmpty()) {
                return part;
            }
        }
        return "Unknown Bank";
    }

    public Map<String, Object> getFolderStatistics(String folderPath) {
        Map<String, Object> stats = new HashMap<>();

        if (folderPath == null || folderPath.trim().isEmpty()) {
            // Check uploaded files first
            String uploadPath = System.getProperty("java.io.tmpdir") + File.separator + "uploaded-loan";
            File uploadDir = new File(uploadPath);

            if (uploadDir.exists() && uploadDir.listFiles() != null && uploadDir.listFiles().length > 0) {
                folderPath = uploadPath;
            } else {
                String userHome = System.getProperty("user.home");
                folderPath = userHome + File.separator + "Desktop" + File.separator + "Loan";
            }
        }

        File loanFolder = new File(folderPath);
        if (!loanFolder.exists()) {
            stats.put("error", "Folder not found");
            return stats;
        }

        int totalPdfs = 0;
        int bankCount = 0;
        List<String> bankNames = new ArrayList<>();

        File[] bankFolders = loanFolder.listFiles(File::isDirectory);
        if (bankFolders != null) {
            bankCount = bankFolders.length;
            for (File bankFolder : bankFolders) {
                bankNames.add(bankFolder.getName());
                totalPdfs += countPdfsInFolder(bankFolder);
            }
        }

        stats.put("totalPdfs", totalPdfs);
        stats.put("bankCount", bankCount);
        stats.put("bankNames", bankNames);
        stats.put("folderPath", folderPath);

        return stats;
    }

    private int countPdfsInFolder(File folder) {
        int count = 0;
        File[] files = folder.listFiles();
        if (files != null) {
            for (File file : files) {
                if (file.isDirectory()) {
                    count += countPdfsInFolder(file);
                } else if (file.getName().toLowerCase().endsWith(".pdf")) {
                    count++;
                }
            }
        }
        return count;
    }
}
