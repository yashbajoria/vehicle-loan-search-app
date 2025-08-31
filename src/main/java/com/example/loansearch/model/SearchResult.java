package com.example.loansearch.model;

public class SearchResult {
    private String fileName;
    private String filePath;
    private String bankName;
    private String matchedText;
    private int matchCount;

    public SearchResult() {}

    public SearchResult(String fileName, String filePath, String bankName, String matchedText, int matchCount) {
        this.fileName = fileName;
        this.filePath = filePath;
        this.bankName = bankName;
        this.matchedText = matchedText;
        this.matchCount = matchCount;
    }

    // Getters and Setters
    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }

    public String getFilePath() { return filePath; }
    public void setFilePath(String filePath) { this.filePath = filePath; }

    public String getBankName() { return bankName; }
    public void setBankName(String bankName) { this.bankName = bankName; }

    public String getMatchedText() { return matchedText; }
    public void setMatchedText(String matchedText) { this.matchedText = matchedText; }

    public int getMatchCount() { return matchCount; }
    public void setMatchCount(int matchCount) { this.matchCount = matchCount; }
}
