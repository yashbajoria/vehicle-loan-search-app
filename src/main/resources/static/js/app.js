// ========================================
// SMART API URL DETECTION
// ========================================
function getApiBaseUrl() {
    const hostname = window.location.hostname;
    const port = window.location.port;
    const protocol = window.location.protocol;

    // Local development detection
    if (hostname === 'localhost' || hostname === '127.0.0.1') {
        return `${protocol}//${hostname}:${port || 8080}/api`;
    }

    // Production - use current origin
    return `${window.location.origin}/api`;
}

const API_BASE_URL = getApiBaseUrl();

// Debug logging (remove in production if needed)
console.log('🌐 Detected Environment:', window.location.hostname);
console.log('🔗 API Base URL:', API_BASE_URL);

// ========================================
// APPLICATION INITIALIZATION
// ========================================
let selectedFiles = [];

document.addEventListener('DOMContentLoaded', function() {
    // Show environment indicator in UI
    showEnvironmentIndicator();

    // Load folder statistics on page load
    loadFolderStats();

    // Allow Enter key to trigger search
    document.getElementById('searchTerm').addEventListener('keypress', function(e) {
        if (e.key === 'Enter') {
            performSearch();
        }
    });
});

function showEnvironmentIndicator() {
    const hostname = window.location.hostname;
    let envText = '';
    let envClass = '';

    if (hostname === 'localhost' || hostname === '127.0.0.1') {
        envText = '🔧 Development Mode (Local)';
        envClass = 'env-local';
    } else {
        envText = '🌐 Production Mode (Hosted)';
        envClass = 'env-prod';
    }

    // Add environment indicator to header (optional)
    const header = document.querySelector('header');
    const envIndicator = document.createElement('div');
    envIndicator.className = `env-indicator ${envClass}`;
    envIndicator.textContent = envText;
    header.appendChild(envIndicator);
}

// ========================================
// FOLDER UPLOAD FUNCTIONALITY
// ========================================
function selectFolder() {
    document.getElementById('folderUpload').click();
}

document.getElementById('folderUpload').addEventListener('change', function(e) {
    selectedFiles = Array.from(e.target.files).filter(file => file.name.toLowerCase().endsWith('.pdf'));

    const uploadBtn = document.getElementById('uploadBtn');
    const statusDiv = document.getElementById('uploadStatus');

    if (selectedFiles.length > 0) {
        uploadBtn.disabled = false;
        statusDiv.style.display = 'block';
        statusDiv.innerHTML = `
            <div class="upload-info">
                ✅ Selected ${selectedFiles.length} PDF files
                <br>Ready to upload!
            </div>
        `;
    } else {
        uploadBtn.disabled = true;
        statusDiv.style.display = 'none';
    }
});

async function uploadFolder() {
    if (selectedFiles.length === 0) {
        showError('Please select PDF files first');
        return;
    }

    const progressDiv = document.getElementById('uploadProgress');
    const uploadBtn = document.getElementById('uploadBtn');

    // Show progress
    progressDiv.style.display = 'block';
    uploadBtn.disabled = true;

    try {
        const formData = new FormData();

        selectedFiles.forEach(file => {
            formData.append('files', file);
        });

        console.log(`📤 Uploading ${selectedFiles.length} files to:`, API_BASE_URL);

        const response = await fetch(`${API_BASE_URL}/upload-folder`, {
            method: 'POST',
            body: formData
        });

        const result = await response.json();

        if (response.ok) {
            document.getElementById('uploadStatus').innerHTML = `
                <div class="upload-success">
                    ✅ Successfully uploaded ${result.uploadedCount} PDFs
                    <br>📊 Banks: ${Object.keys(result.bankStats).join(', ')}
                    <br>Now you can search through your uploaded PDFs!
                </div>
            `;

            document.getElementById('clearBtn').style.display = 'inline-block';

            // Refresh folder stats
            loadFolderStats();

        } else {
            throw new Error(result.error || 'Upload failed');
        }

    } catch (error) {
        console.error('Upload error:', error);
        showError('Upload failed: ' + error.message);
    } finally {
        progressDiv.style.display = 'none';
        uploadBtn.disabled = false;
    }
}

async function clearUploads() {
    try {
        const response = await fetch(`${API_BASE_URL}/clear-uploads`, {
            method: 'POST'
        });

        const result = await response.json();

        if (response.ok) {
            document.getElementById('uploadStatus').innerHTML = `
                <div class="upload-info">
                    🗑️ Uploaded files cleared. You can upload new files or use local folder.
                </div>
            `;
            document.getElementById('clearBtn').style.display = 'none';
            loadFolderStats();
        }

    } catch (error) {
        showError('Failed to clear uploads: ' + error.message);
    }
}

// ========================================
// FOLDER STATISTICS
// ========================================
async function loadFolderStats() {
    try {
        const folderPath = document.getElementById('folderPath').value.trim();
        const url = folderPath ?
            `${API_BASE_URL}/folder-stats?folderPath=${encodeURIComponent(folderPath)}` :
            `${API_BASE_URL}/folder-stats`;

        console.log('📊 Loading folder stats from:', url);

        const response = await fetch(url);
        const data = await response.json();

        if (data.error) {
            showError(data.error);
            return;
        }

        displayFolderStats(data);
    } catch (error) {
        console.error('Error loading folder stats:', error);
        showError('Could not load folder statistics. Check if backend is running.');
    }
}

function displayFolderStats(stats) {
    const statsSection = document.getElementById('statsSection');
    const statsContent = document.getElementById('statsContent');

    const bankList = stats.bankNames && stats.bankNames.length > 0 ?
        stats.bankNames.join(', ') : 'None found';

    statsContent.innerHTML = `
        <div class="stat-item">
            <span><strong>📁 Folder Path:</strong></span>
            <span>${stats.folderPath}</span>
        </div>
        <div class="stat-item">
            <span><strong>🏦 Banks:</strong></span>
            <span>${stats.bankCount}</span>
        </div>
        <div class="stat-item">
            <span><strong>📄 Total PDFs:</strong></span>
            <span>${stats.totalPdfs}</span>
        </div>
        <div class="stat-item">
            <span><strong>🏦 Bank Names:</strong></span>
            <span>${bankList}</span>
        </div>
    `;

    statsSection.style.display = 'block';
}

// ========================================
// SEARCH FUNCTIONALITY
// ========================================
async function performSearch() {
    const searchTerm = document.getElementById('searchTerm').value.trim();
    const folderPath = document.getElementById('folderPath').value.trim();

    if (!searchTerm) {
        showError('Please enter a search term');
        return;
    }

    // Show loading
    document.getElementById('loading').style.display = 'block';
    document.getElementById('resultsSection').style.display = 'none';
    document.getElementById('error').style.display = 'none';

    try {
        console.log('🔍 Searching for:', searchTerm);

        const response = await fetch(`${API_BASE_URL}/search`, {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json',
            },
            body: JSON.stringify({
                searchTerm: searchTerm,
                folderPath: folderPath || null
            })
        });

        const data = await response.json();

        if (!response.ok) {
            throw new Error(data.message || data || 'Search failed');
        }

        displaySearchResults(data, searchTerm);

    } catch (error) {
        console.error('Search error:', error);
        showError(`Search failed: ${error.message}`);
    } finally {
        document.getElementById('loading').style.display = 'none';
    }
}

function displaySearchResults(results, searchTerm) {
    const resultsSection = document.getElementById('resultsSection');
    const resultsCount = document.getElementById('resultsCount');
    const resultsContent = document.getElementById('resultsContent');

    if (!results || results.length === 0) {
        resultsContent.innerHTML = `
            <div class="no-results">
                <h3>🔍 No matches found</h3>
                <p>No PDFs contain the search term: "<strong>${searchTerm}</strong>"</p>
                <p>Try searching with:</p>
                <ul style="text-align: left; display: inline-block; margin-top: 10px;">
                    <li>Vehicle registration number (e.g., MH12AB1234)</li>
                    <li>Last 4 digits of registration (e.g., 1234)</li>
                    <li>Loan amount or EMI amount</li>
                    <li>Bank name or loan application number</li>
                </ul>
            </div>
        `;
        resultsCount.innerHTML = `Found 0 results for "<strong>${searchTerm}</strong>"`;
    } else {
        const totalMatches = results.reduce((sum, result) => sum + result.matchCount, 0);
        resultsCount.innerHTML = `Found <strong>${totalMatches}</strong> matches in <strong>${results.length}</strong> PDFs for "<strong>${searchTerm}</strong>" (showing first occurrence per PDF)`;

        resultsContent.innerHTML = results.map((result, index) => {
            const moreText = result.matchCount > 1 ?
                `<div style="margin-top: 10px; color: #667eea; font-style: italic;">
                    💡 ${result.matchCount - 1} more occurrence${result.matchCount > 2 ? 's' : ''} found in this PDF
                </div>` : '';

            return `
                <div class="result-item">
                    <div class="result-header">
                        <div class="file-name">📄 ${result.fileName}</div>
                        <div>
                            <span class="bank-name">${result.bankName}</span>
                            <span class="match-count">${result.matchCount} matches</span>
                        </div>
                    </div>
                    <div class="file-path-container">
                        <div class="file-path">📍 ${result.filePath}</div>
                        <div class="pdf-actions">
                            <button class="open-pdf-btn" onclick="openPdf('${result.filePath.replace(/\\/g, '\\\\')}')">
                                📖 Open PDF
                            </button>
                            <button class="download-pdf-btn" onclick="downloadPdf('${result.filePath.replace(/\\/g, '\\\\')}', '${result.fileName}')">
                                ⬇️ Download
                            </button>
                        </div>
                    </div>
                    <div class="matched-text">${formatMatchedText(result.matchedText)}</div>
                    ${moreText}
                </div>
            `;
        }).join('');
    }

    resultsSection.style.display = 'block';
}

// ========================================
// PDF OPERATIONS
// ========================================
async function openPdf(filePath) {
    try {
        const url = `${API_BASE_URL}/open-pdf?filePath=${encodeURIComponent(filePath)}`;
        console.log('📖 Opening PDF:', url);
        window.open(url, '_blank');

    } catch (error) {
        console.error('Error opening PDF:', error);
        showError('Failed to open PDF: ' + error.message);
    }
}

function downloadPdf(filePath, fileName) {
    try {
        const url = `${API_BASE_URL}/download-pdf?filePath=${encodeURIComponent(filePath)}`;
        console.log('⬇️ Downloading PDF:', fileName);

        const link = document.createElement('a');
        link.href = url;
        link.download = fileName;
        document.body.appendChild(link);
        link.click();
        document.body.removeChild(link);

    } catch (error) {
        console.error('Error downloading PDF:', error);
        showError('Failed to download PDF: ' + error.message);
    }
}

// ========================================
// UTILITY FUNCTIONS
// ========================================
function formatMatchedText(text) {
    if (!text) return 'No preview available';

    // Replace **text** with highlighted spans
    return text.replace(/\*\*(.*?)\*\*/g, '<span style="background-color: #ffeb3b; padding: 2px 4px; border-radius: 3px; font-weight: bold;">$1</span>');
}

function showError(message) {
    const errorDiv = document.getElementById('error');
    errorDiv.textContent = message;
    errorDiv.style.display = 'block';

    console.error('❌ Error:', message);

    // Hide error after 5 seconds
    setTimeout(() => {
        errorDiv.style.display = 'none';
    }, 5000);
}

// Refresh folder stats when folder path changes
document.getElementById('folderPath').addEventListener('change', loadFolderStats);
