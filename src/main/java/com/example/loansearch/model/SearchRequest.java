package com.example.loansearch.model;

public class SearchRequest {
    private String searchTerm;
    private String folderPath;

    public SearchRequest() {}

    public SearchRequest(String searchTerm, String folderPath) {
        this.searchTerm = searchTerm;
        this.folderPath = folderPath;
    }

    // Getters and Setters
    public String getSearchTerm() { return searchTerm; }
    public void setSearchTerm(String searchTerm) { this.searchTerm = searchTerm; }

    public String getFolderPath() { return folderPath; }
    public void setFolderPath(String folderPath) { this.folderPath = folderPath; }
}
