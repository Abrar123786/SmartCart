package com.smartcart.services;

import com.smartcart.models.Product;
import com.smartcart.models.ShoppingListItem;
import com.smartcart.pages.CartPage.CartItem;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Validates actual shopping cart contents and browser localStorage persistence
 * against the original requirements from shopping-list.csv.
 */
public class CartValidationService {

    /**
     * Captures what was attempted and selected for a single CSV requirement during Selenium execution.
     */
    public static class SelectionAttempt {

        private final ShoppingListItem requirement;
        private final Product selectedProduct;
        private final double smartScore;
        private final String selectionReason;
        private final String failureReason;

        public SelectionAttempt(
                ShoppingListItem requirement,
                Product selectedProduct,
                double smartScore,
                String selectionReason,
                String failureReason) {
            this.requirement = requirement;
            this.selectedProduct = selectedProduct;
            this.smartScore = smartScore;
            this.selectionReason = selectionReason == null ? "" : selectionReason;
            this.failureReason = failureReason == null ? "" : failureReason;
        }

        public ShoppingListItem getRequirement() {
            return requirement;
        }

        public Product getSelectedProduct() {
            return selectedProduct;
        }

        public double getSmartScore() {
            return smartScore;
        }

        public String getSelectionReason() {
            return selectionReason;
        }

        public String getFailureReason() {
            return failureReason;
        }
    }

    /**
     * Validation outcome for one CSV requirement row.
     */
    public static class ItemValidationResult {

        private final String requestedProduct;
        private final String mode;
        private final String requestedBrand;
        private final String selectedProductId;
        private final String selectedProductName;
        private final String selectedBrand;
        private final double selectedPrice;
        private final int expectedQuantity;
        private final int actualQuantity;
        private final double lineSubtotal;
        private final boolean passed;
        private final String status;
        private final String message;

        public ItemValidationResult(
                String requestedProduct,
                String mode,
                String requestedBrand,
                String selectedProductId,
                String selectedProductName,
                String selectedBrand,
                double selectedPrice,
                int expectedQuantity,
                int actualQuantity,
                double lineSubtotal,
                boolean passed,
                String message) {
            this.requestedProduct = requestedProduct;
            this.mode = mode;
            this.requestedBrand = requestedBrand;
            this.selectedProductId = selectedProductId;
            this.selectedProductName = selectedProductName;
            this.selectedBrand = selectedBrand;
            this.selectedPrice = selectedPrice;
            this.expectedQuantity = expectedQuantity;
            this.actualQuantity = actualQuantity;
            this.lineSubtotal = lineSubtotal;
            this.passed = passed;
            this.status = passed ? "SUCCESS" : "FAILED";
            this.message = message;
        }

        public String getRequestedProduct() {
            return requestedProduct;
        }

        public String getMode() {
            return mode;
        }

        public String getRequestedBrand() {
            return requestedBrand;
        }

        public String getSelectedProductId() {
            return selectedProductId;
        }

        public String getSelectedProductName() {
            return selectedProductName;
        }

        public String getSelectedBrand() {
            return selectedBrand;
        }

        public double getSelectedPrice() {
            return selectedPrice;
        }

        public int getExpectedQuantity() {
            return expectedQuantity;
        }

        public int getActualQuantity() {
            return actualQuantity;
        }

        public double getLineSubtotal() {
            return lineSubtotal;
        }

        public boolean isPassed() {
            return passed;
        }

        public String getStatus() {
            return status;
        }

        public String getMessage() {
            return message;
        }
    }

    /**
     * Aggregated validation summary covering all CSV rows, bill math, and persistence checks.
     */
    public static class CartValidationSummary {

        private final String executionTimestamp;
        private final String targetUrl;
        private final int totalRequestedProducts;
        private final int succeededProducts;
        private final int failedProducts;
        private final double cartSubtotal;
        private final double deliveryCharge;
        private final double cartTotal;
        private final boolean persistenceVerified;
        private final boolean overallPassed;
        private final List<ItemValidationResult> itemResults;
        private final List<String> cartErrors;

        public CartValidationSummary(
                String executionTimestamp,
                String targetUrl,
                int totalRequestedProducts,
                int succeededProducts,
                int failedProducts,
                double cartSubtotal,
                double deliveryCharge,
                double cartTotal,
                boolean persistenceVerified,
                boolean overallPassed,
                List<ItemValidationResult> itemResults,
                List<String> cartErrors) {
            this.executionTimestamp = executionTimestamp;
            this.targetUrl = targetUrl;
            this.totalRequestedProducts = totalRequestedProducts;
            this.succeededProducts = succeededProducts;
            this.failedProducts = failedProducts;
            this.cartSubtotal = cartSubtotal;
            this.deliveryCharge = deliveryCharge;
            this.cartTotal = cartTotal;
            this.persistenceVerified = persistenceVerified;
            this.overallPassed = overallPassed;
            this.itemResults = Collections.unmodifiableList(itemResults);
            this.cartErrors = Collections.unmodifiableList(cartErrors);
        }

        public String getExecutionTimestamp() {
            return executionTimestamp;
        }

        public String getTargetUrl() {
            return targetUrl;
        }

        public int getTotalRequestedProducts() {
            return totalRequestedProducts;
        }

        public int getSucceededProducts() {
            return succeededProducts;
        }

        public int getFailedProducts() {
            return failedProducts;
        }

        public double getCartSubtotal() {
            return cartSubtotal;
        }

        public double getDeliveryCharge() {
            return deliveryCharge;
        }

        public double getCartTotal() {
            return cartTotal;
        }

        public boolean isPersistenceVerified() {
            return persistenceVerified;
        }

        public boolean isOverallPassed() {
            return overallPassed;
        }

        public List<ItemValidationResult> getItemResults() {
            return itemResults;
        }

        public List<String> getCartErrors() {
            return cartErrors;
        }
    }

    /**
     * Validates all selection attempts against the refreshed cart DOM and browser localStorage.
     */
    public CartValidationSummary validate(
            String targetUrl,
            List<SelectionAttempt> attempts,
            List<CartItem> domCartItems,
            List<CartItem> localStorageItems,
            double domSubtotal,
            double domDeliveryCharge,
            double domGrandTotal,
            boolean refreshCompleted) {

        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));

        List<SelectionAttempt> safeAttempts = attempts == null ? Collections.emptyList() : attempts;
        List<CartItem> safeDomItems = domCartItems == null ? Collections.emptyList() : domCartItems;
        List<CartItem> safeStorageItems = localStorageItems == null ? Collections.emptyList() : localStorageItems;

        Map<String, CartItem> domById = new LinkedHashMap<>();
        for (CartItem item : safeDomItems) {
            domById.put(item.getProductId(), item);
        }

        Map<String, CartItem> storageById = new LinkedHashMap<>();
        for (CartItem item : safeStorageItems) {
            storageById.put(item.getProductId(), item);
        }

        // Accumulate expected quantity per selected product ID in case multiple rows map to one product
        Map<String, Integer> expectedQtyByProductId = new LinkedHashMap<>();
        for (SelectionAttempt attempt : safeAttempts) {
            if (attempt.getSelectedProduct() != null) {
                expectedQtyByProductId.merge(
                        attempt.getSelectedProduct().getId(),
                        attempt.getRequirement().getQuantity(),
                        Integer::sum);
            }
        }

        List<ItemValidationResult> itemResults = new ArrayList<>();
        int succeeded = 0;
        int failed = 0;

        for (SelectionAttempt attempt : safeAttempts) {
            ShoppingListItem req = attempt.getRequirement();
            Product selected = attempt.getSelectedProduct();

            if (selected == null) {
                failed++;
                String reason = attempt.getFailureReason().isBlank()
                        ? "Product unavailable or no matching alternatives found."
                        : attempt.getFailureReason();
                itemResults.add(new ItemValidationResult(
                        req.getProduct(),
                        req.getMode().getDisplayName(),
                        req.getBrand() == null ? "-" : req.getBrand(),
                        "-",
                        "Unavailable",
                        "-",
                        0.0,
                        req.getQuantity(),
                        0,
                        0.0,
                        false,
                        reason));
                continue;
            }

            CartItem actualDom = domById.get(selected.getId());
            CartItem actualStorage = storageById.get(selected.getId());
            int expectedTotalForId = expectedQtyByProductId.getOrDefault(selected.getId(), req.getQuantity());

            if (actualDom == null) {
                failed++;
                itemResults.add(new ItemValidationResult(
                        req.getProduct(),
                        req.getMode().getDisplayName(),
                        req.getBrand() == null ? "-" : req.getBrand(),
                        selected.getId(),
                        selected.getName(),
                        selected.getBrand(),
                        selected.getPrice(),
                        req.getQuantity(),
                        0,
                        0.0,
                        false,
                        "Selected product was missing from the shopping cart after Add to Cart."));
                continue;
            }

            List<String> rowErrors = new ArrayList<>();
            if (!actualDom.getName().equals(selected.getName())) {
                rowErrors.add("Cart item name '" + actualDom.getName()
                        + "' does not match selected '" + selected.getName() + "'.");
            }
            if (Math.abs(actualDom.getUnitPrice() - selected.getPrice()) > 0.01) {
                rowErrors.add(String.format("Unit price mismatch: expected %.2f, actual %.2f.",
                        selected.getPrice(), actualDom.getUnitPrice()));
            }
            if (actualDom.getQuantity() != expectedTotalForId) {
                rowErrors.add(String.format("Quantity mismatch: expected %d, actual %d.",
                        expectedTotalForId, actualDom.getQuantity()));
            }
            double expectedLineSubtotal = actualDom.getUnitPrice() * actualDom.getQuantity();
            if (Math.abs(actualDom.getSubtotal() - expectedLineSubtotal) > 0.01) {
                rowErrors.add(String.format("Subtotal mismatch: expected %.2f, actual %.2f.",
                        expectedLineSubtotal, actualDom.getSubtotal()));
            }
            if (actualStorage == null) {
                rowErrors.add("Item missing from browser localStorage['smartcart_cart'].");
            } else if (actualStorage.getQuantity() != actualDom.getQuantity()) {
                rowErrors.add(String.format("localStorage quantity (%d) differs from DOM (%d).",
                        actualStorage.getQuantity(), actualDom.getQuantity()));
            }

            if (rowErrors.isEmpty()) {
                succeeded++;
                String okMsg = attempt.getSelectionReason().isBlank()
                        ? "Verified in cart and localStorage."
                        : attempt.getSelectionReason();
                itemResults.add(new ItemValidationResult(
                        req.getProduct(),
                        req.getMode().getDisplayName(),
                        req.getBrand() == null ? "-" : req.getBrand(),
                        selected.getId(),
                        selected.getName(),
                        selected.getBrand(),
                        selected.getPrice(),
                        req.getQuantity(),
                        actualDom.getQuantity(),
                        actualDom.getSubtotal(),
                        true,
                        okMsg));
            } else {
                failed++;
                itemResults.add(new ItemValidationResult(
                        req.getProduct(),
                        req.getMode().getDisplayName(),
                        req.getBrand() == null ? "-" : req.getBrand(),
                        selected.getId(),
                        selected.getName(),
                        selected.getBrand(),
                        selected.getPrice(),
                        req.getQuantity(),
                        actualDom.getQuantity(),
                        actualDom.getSubtotal(),
                        false,
                        String.join(" ", rowErrors)));
            }
        }

        List<String> cartErrors = new ArrayList<>();
        // Ensure no unexpected extra items exist in DOM cart
        for (CartItem domItem : safeDomItems) {
            if (!expectedQtyByProductId.containsKey(domItem.getProductId())) {
                cartErrors.add("Unexpected product present in cart: "
                        + domItem.getName() + " (" + domItem.getProductId() + ").");
            }
        }

        double computedDomSubtotal = safeDomItems.stream().mapToDouble(CartItem::getSubtotal).sum();
        if (Math.abs(computedDomSubtotal - domSubtotal) > 0.01) {
            cartErrors.add(String.format(
                    "Cart subtotal calculation mismatch: sum of items %.2f vs DOM %.2f.",
                    computedDomSubtotal, domSubtotal));
        }

        if (Math.abs((domSubtotal + domDeliveryCharge) - domGrandTotal) > 0.01) {
            cartErrors.add(String.format(
                    "Cart grand total calculation mismatch: subtotal (%.2f) + delivery (%.2f) != DOM total (%.2f).",
                    domSubtotal, domDeliveryCharge, domGrandTotal));
        }

        boolean storageMatchesDom = verifyStorageMatchesDom(safeDomItems, safeStorageItems, cartErrors);
        boolean persistenceVerified = refreshCompleted && storageMatchesDom;
        if (!refreshCompleted) {
            cartErrors.add("Browser refresh persistence check did not complete.");
        }

        boolean overallPassed = !safeAttempts.isEmpty()
                && failed == 0
                && cartErrors.isEmpty()
                && persistenceVerified;

        return new CartValidationSummary(
                timestamp,
                targetUrl,
                safeAttempts.size(),
                succeeded,
                failed,
                domSubtotal,
                domDeliveryCharge,
                domGrandTotal,
                persistenceVerified,
                overallPassed,
                itemResults,
                cartErrors);
    }

    private boolean verifyStorageMatchesDom(
            List<CartItem> domItems,
            List<CartItem> storageItems,
            List<String> cartErrors) {
        if (domItems.isEmpty() && storageItems.isEmpty()) {
            return true;
        }
        if (domItems.size() != storageItems.size()) {
            cartErrors.add(String.format(
                    "localStorage item count (%d) does not match refreshed DOM cart count (%d).",
                    storageItems.size(), domItems.size()));
            return false;
        }
        Map<String, CartItem> storageMap = new LinkedHashMap<>();
        for (CartItem item : storageItems) {
            storageMap.put(item.getProductId(), item);
        }
        for (CartItem dom : domItems) {
            CartItem stored = storageMap.get(dom.getProductId());
            if (stored == null) {
                cartErrors.add("Product ID " + dom.getProductId() + " missing from localStorage after refresh.");
                return false;
            }
            if (stored.getQuantity() != dom.getQuantity()) {
                cartErrors.add("Product ID " + dom.getProductId() + " quantity mismatch between DOM and localStorage.");
                return false;
            }
        }
        return true;
    }
}
