package com.smartcart.services;

import com.smartcart.services.CartValidationService.CartValidationSummary;
import com.smartcart.services.CartValidationService.ItemValidationResult;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

/**
 * Generates a self-contained HTML execution report (SmartCart-Automation-Report.html)
 * and a companion machine-readable JSON validation summary for CI/Jenkins gates.
 */
public class HtmlReportGenerator {

    public static final String REPORT_FILENAME = "SmartCart-Automation-Report.html";
    public static final String VALIDATION_JSON_FILENAME = "cart-validation-result.json";

    /**
     * Resolves the output directory for reports from {@code -Dreport.output.dir},
     * {@code REPORT_OUTPUT_DIR}, or the current working directory.
     */
    public static Path resolveOutputDirectory() {
        String sysProp = System.getProperty("report.output.dir", "").trim();
        if (!sysProp.isBlank()) {
            return Path.of(sysProp);
        }
        String envVar = System.getenv("REPORT_OUTPUT_DIR");
        if (envVar != null && !envVar.isBlank()) {
            return Path.of(envVar.trim());
        }
        return Path.of(".");
    }

    /**
     * Writes both {@code SmartCart-Automation-Report.html} and {@code cart-validation-result.json}
     * into {@code outputDir}.
     *
     * @return path to the generated HTML report
     */
    public Path writeReports(CartValidationSummary summary, Path outputDir) {
        if (summary == null) {
            throw new IllegalArgumentException("CartValidationSummary must not be null.");
        }
        Path targetDir = outputDir == null ? Path.of(".") : outputDir;
        try {
            Files.createDirectories(targetDir);
            Path htmlPath = targetDir.resolve(REPORT_FILENAME);
            Path jsonPath = targetDir.resolve(VALIDATION_JSON_FILENAME);

            Files.writeString(htmlPath, buildHtml(summary), StandardCharsets.UTF_8);
            Files.writeString(jsonPath, buildJson(summary), StandardCharsets.UTF_8);
            return htmlPath;
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to write SmartCart automation report to " + targetDir, ex);
        }
    }

    public String buildHtml(CartValidationSummary summary) {
        String statusBadge = summary.isOverallPassed() ? "PASSED" : "FAILED";
        String statusClass = summary.isOverallPassed() ? "badge-success" : "badge-fail";
        String persistenceText = summary.isPersistenceVerified() ? "VERIFIED (Survived Refresh &amp; localStorage)" : "FAILED";
        String persistenceClass = summary.isPersistenceVerified() ? "text-success" : "text-fail";

        StringBuilder rowsHtml = new StringBuilder();
        for (ItemValidationResult item : summary.getItemResults()) {
            String rowBadgeClass = item.isPassed() ? "badge-success" : "badge-fail";
            rowsHtml.append("<tr>\n")
                    .append("  <td><strong>").append(escapeHtml(item.getRequestedProduct())).append("</strong></td>\n")
                    .append("  <td><span class=\"mode-pill\">").append(escapeHtml(item.getMode())).append("</span></td>\n")
                    .append("  <td>").append(escapeHtml(item.getSelectedProductName())).append("<br><small class=\"muted\">ID: ")
                    .append(escapeHtml(item.getSelectedProductId())).append("</small></td>\n")
                    .append("  <td>").append(escapeHtml(item.getSelectedBrand())).append("</td>\n")
                    .append("  <td class=\"num\">").append(item.getSelectedPrice() > 0 ? "&#8377;" + formatMoney(item.getSelectedPrice()) : "-").append("</td>\n")
                    .append("  <td class=\"num\">").append(item.getExpectedQuantity()).append("</td>\n")
                    .append("  <td class=\"num\">").append(item.getActualQuantity()).append("</td>\n")
                    .append("  <td class=\"num\">").append(item.getLineSubtotal() > 0 ? "&#8377;" + formatMoney(item.getLineSubtotal()) : "-").append("</td>\n")
                    .append("  <td><span class=\"badge ").append(rowBadgeClass).append("\">").append(escapeHtml(item.getStatus())).append("</span></td>\n")
                    .append("  <td>").append(escapeHtml(item.getMessage())).append("</td>\n")
                    .append("</tr>\n");
        }

        StringBuilder errorsHtml = new StringBuilder();
        if (!summary.getCartErrors().isEmpty()) {
            errorsHtml.append("<section class=\"errors-box\">\n")
                    .append("  <h2>Cart-Level Validation Errors</h2>\n")
                    .append("  <ul>\n");
            for (String err : summary.getCartErrors()) {
                errorsHtml.append("    <li>").append(escapeHtml(err)).append("</li>\n");
            }
            errorsHtml.append("  </ul>\n</section>\n");
        }

        String template = """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                  <meta charset="UTF-8">
                  <meta name="viewport" content="width=device-width, initial-scale=1.0">
                  <title>SmartCart Automation Report</title>
                  <style>
                    body { font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif; background: #f8fafc; color: #0f172a; margin: 0; padding: 32px 20px; }
                    .container { max-width: 1180px; margin: 0 auto; background: #ffffff; border: 1px solid #e2e8f0; border-radius: 16px; box-shadow: 0 4px 20px rgba(15, 23, 42, 0.06); overflow: hidden; }
                    .header { background: #14532d; color: #ffffff; padding: 24px 32px; display: flex; flex-wrap: wrap; justify-content: space-between; align-items: center; gap: 16px; }
                    .header h1 { margin: 0; font-size: 24px; }
                    .header p { margin: 4px 0 0; color: #bbf7d0; font-size: 13px; }
                    .badge { display: inline-block; padding: 5px 12px; border-radius: 999px; font-size: 12px; font-weight: 700; letter-spacing: 0.4px; }
                    .badge-success { background: #dcfce7; color: #166534; }
                    .badge-fail { background: #fee2e2; color: #991b1b; }
                    .mode-pill { display: inline-block; padding: 3px 9px; border-radius: 6px; background: #f1f5f9; color: #334155; font-size: 11px; font-weight: 700; }
                    .summary-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(180px, 1fr)); gap: 14px; padding: 24px 32px; background: #f8fafc; border-bottom: 1px solid #e2e8f0; }
                    .card { background: #ffffff; border: 1px solid #e2e8f0; border-radius: 12px; padding: 14px 16px; }
                    .card .label { font-size: 11px; text-transform: uppercase; letter-spacing: 0.6px; color: #64748b; font-weight: 700; }
                    .card .value { font-size: 22px; font-weight: 800; margin-top: 6px; color: #0f172a; }
                    .text-success { color: #15803d !important; font-size: 14px !important; }
                    .text-fail { color: #b91c1c !important; font-size: 14px !important; }
                    .section { padding: 24px 32px; }
                    .section h2 { margin: 0 0 14px; font-size: 17px; color: #0f172a; }
                    table { width: 100%; border-collapse: collapse; font-size: 13px; }
                    th { text-align: left; background: #f1f5f9; color: #334155; font-weight: 700; padding: 10px 12px; border-bottom: 2px solid #cbd5e1; }
                    td { padding: 10px 12px; border-bottom: 1px solid #e2e8f0; vertical-align: top; }
                    th.num, td.num { text-align: right; font-variant-numeric: tabular-nums; }
                    .muted { color: #64748b; }
                    .totals { display: flex; flex-wrap: wrap; gap: 24px; padding: 18px 32px 26px; border-top: 1px solid #e2e8f0; background: #fafafa; font-size: 14px; }
                    .totals div strong { color: #0f172a; }
                    .errors-box { margin: 0 32px 24px; padding: 16px 20px; border-radius: 12px; background: #fef2f2; border: 1px solid #fecaca; color: #991b1b; }
                    .errors-box h2 { margin: 0 0 8px; font-size: 15px; }
                    .errors-box ul { margin: 0; padding-left: 20px; font-size: 13px; }
                  </style>
                </head>
                <body>
                  <div class="container">
                    <div class="header">
                      <div>
                        <h1>SmartCart Shopping Automation Report</h1>
                        <p>Executed at {{TIMESTAMP}} &bull; Target: {{TARGET_URL}}</p>
                      </div>
                      <span class="badge {{STATUS_CLASS}}">OVERALL: {{STATUS_BADGE}}</span>
                    </div>

                    <div class="summary-grid">
                      <div class="card">
                        <div class="label">Total Requested</div>
                        <div class="value">{{TOTAL_REQUESTED}}</div>
                      </div>
                      <div class="card">
                        <div class="label">Successfully Added</div>
                        <div class="value">{{SUCCEEDED_COUNT}}</div>
                      </div>
                      <div class="card">
                        <div class="label">Failed Products</div>
                        <div class="value">{{FAILED_COUNT}}</div>
                      </div>
                      <div class="card">
                        <div class="label">Cart Total</div>
                        <div class="value">&#8377;{{CART_TOTAL}}</div>
                      </div>
                      <div class="card">
                        <div class="label">Refresh &amp; Storage</div>
                        <div class="value {{PERSISTENCE_CLASS}}">{{PERSISTENCE_TEXT}}</div>
                      </div>
                    </div>

                    <div class="section">
                      <h2>Product Selection &amp; Cart Validation Details</h2>
                      <table>
                        <thead>
                          <tr>
                            <th>Requested Product</th>
                            <th>Mode</th>
                            <th>Selected Product</th>
                            <th>Brand</th>
                            <th class="num">Unit Price</th>
                            <th class="num">Expected Qty</th>
                            <th class="num">Actual Qty</th>
                            <th class="num">Subtotal</th>
                            <th>Status</th>
                            <th>Validation / Selection Notes</th>
                          </tr>
                        </thead>
                        <tbody>
                          {{ITEM_ROWS}}
                        </tbody>
                      </table>
                    </div>

                    {{ERRORS_SECTION}}

                    <div class="totals">
                      <div>Items Subtotal: <strong>&#8377;{{CART_SUBTOTAL}}</strong></div>
                      <div>Delivery Charges: <strong>{{DELIVERY_TEXT}}</strong></div>
                      <div>Grand Total: <strong>&#8377;{{CART_TOTAL}}</strong></div>
                    </div>
                  </div>
                </body>
                </html>
                """;

        return template
                .replace("{{TIMESTAMP}}", escapeHtml(summary.getExecutionTimestamp()))
                .replace("{{TARGET_URL}}", escapeHtml(summary.getTargetUrl()))
                .replace("{{STATUS_CLASS}}", statusClass)
                .replace("{{STATUS_BADGE}}", statusBadge)
                .replace("{{TOTAL_REQUESTED}}", String.valueOf(summary.getTotalRequestedProducts()))
                .replace("{{SUCCEEDED_COUNT}}", String.valueOf(summary.getSucceededProducts()))
                .replace("{{FAILED_COUNT}}", String.valueOf(summary.getFailedProducts()))
                .replace("{{CART_TOTAL}}", formatMoney(summary.getCartTotal()))
                .replace("{{PERSISTENCE_CLASS}}", persistenceClass)
                .replace("{{PERSISTENCE_TEXT}}", persistenceText)
                .replace("{{ITEM_ROWS}}", rowsHtml.toString())
                .replace("{{ERRORS_SECTION}}", errorsHtml.toString())
                .replace("{{CART_SUBTOTAL}}", formatMoney(summary.getCartSubtotal()))
                .replace("{{DELIVERY_TEXT}}",
                        summary.getDeliveryCharge() == 0.0
                                ? "FREE"
                                : "&#8377;" + formatMoney(summary.getDeliveryCharge()));
    }

    public String buildJson(CartValidationSummary summary) {
        StringBuilder sb = new StringBuilder();
        sb.append("{\n");
        sb.append("  \"executionTimestamp\": \"").append(escapeJson(summary.getExecutionTimestamp())).append("\",\n");
        sb.append("  \"targetUrl\": \"").append(escapeJson(summary.getTargetUrl())).append("\",\n");
        sb.append("  \"overallPassed\": ").append(summary.isOverallPassed()).append(",\n");
        sb.append("  \"totalRequestedProducts\": ").append(summary.getTotalRequestedProducts()).append(",\n");
        sb.append("  \"succeededProducts\": ").append(summary.getSucceededProducts()).append(",\n");
        sb.append("  \"failedProducts\": ").append(summary.getFailedProducts()).append(",\n");
        sb.append("  \"persistenceVerified\": ").append(summary.isPersistenceVerified()).append(",\n");
        sb.append("  \"cartSubtotal\": ").append(formatMoney(summary.getCartSubtotal())).append(",\n");
        sb.append("  \"deliveryCharge\": ").append(formatMoney(summary.getDeliveryCharge())).append(",\n");
        sb.append("  \"cartTotal\": ").append(formatMoney(summary.getCartTotal())).append(",\n");
        sb.append("  \"items\": [\n");

        for (int i = 0; i < summary.getItemResults().size(); i++) {
            ItemValidationResult item = summary.getItemResults().get(i);
            sb.append("    {")
                    .append("\"requestedProduct\": \"").append(escapeJson(item.getRequestedProduct())).append("\", ")
                    .append("\"mode\": \"").append(escapeJson(item.getMode())).append("\", ")
                    .append("\"selectedProductId\": \"").append(escapeJson(item.getSelectedProductId())).append("\", ")
                    .append("\"selectedProductName\": \"").append(escapeJson(item.getSelectedProductName())).append("\", ")
                    .append("\"brand\": \"").append(escapeJson(item.getSelectedBrand())).append("\", ")
                    .append("\"unitPrice\": ").append(formatMoney(item.getSelectedPrice())).append(", ")
                    .append("\"expectedQuantity\": ").append(item.getExpectedQuantity()).append(", ")
                    .append("\"actualQuantity\": ").append(item.getActualQuantity()).append(", ")
                    .append("\"status\": \"").append(escapeJson(item.getStatus())).append("\", ")
                    .append("\"message\": \"").append(escapeJson(item.getMessage())).append("\"")
                    .append("}");
            if (i < summary.getItemResults().size() - 1) {
                sb.append(",");
            }
            sb.append("\n");
        }
        sb.append("  ]\n");
        sb.append("}\n");
        return sb.toString();
    }

    private String formatMoney(double value) {
        if (value == Math.floor(value)) {
            return String.valueOf((long) value);
        }
        return String.format(Locale.ROOT, "%.2f", value);
    }

    private String escapeHtml(String raw) {
        if (raw == null) {
            return "";
        }
        return raw.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }

    private String escapeJson(String raw) {
        if (raw == null) {
            return "";
        }
        return raw.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r");
    }
}
