package com.smartcart.services;

import com.smartcart.models.Product;
import com.smartcart.models.ShoppingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

/**
 * Evaluates, scores, ranks, and selects optimal grocery product alternatives
 * across four shopping preference modes: PREMIUM, BUDGET, BRAND, and BALANCED.
 */
public class ProductSelectionService {

    public static final double BALANCED_RATING_WEIGHT = 0.60;
    public static final double BALANCED_PRICE_WEIGHT = 0.40;
    public static final double PREMIUM_RATING_WEIGHT = 0.80;
    public static final double PREMIUM_PRICE_WEIGHT = 0.20;
    public static final double MAX_RATING = 5.0;
    private static final double SCORE_TIE_EPSILON = 1e-9;

    /**
     * Represents a ranked product along with its component scores, Smart Score, and selection rationale.
     */
    public static class ScoredProduct {

        private final Product product;
        private final double ratingScore;
        private final double priceScore;
        private final double smartScore;
        private final String selectionReason;

        public ScoredProduct(
                Product product,
                double ratingScore,
                double priceScore,
                double smartScore,
                String selectionReason) {
            this.product = product;
            this.ratingScore = ratingScore;
            this.priceScore = priceScore;
            this.smartScore = smartScore;
            this.selectionReason = selectionReason;
        }

        public Product getProduct() {
            return product;
        }

        public double getRatingScore() {
            return ratingScore;
        }

        public double getPriceScore() {
            return priceScore;
        }

        public double getSmartScore() {
            return smartScore;
        }

        public String getSelectionReason() {
            return selectionReason;
        }
    }

    /**
     * Filters out null, invalid, or out-of-stock product entries.
     *
     * @param products raw list of candidate products
     * @return immutable list of eligible products
     */
    public List<Product> sanitizeProducts(List<Product> products) {
        if (products == null || products.isEmpty()) {
            return Collections.emptyList();
        }
        return products.stream()
                .filter(this::isEligibleProduct)
                .toList();
    }

    /**
     * MODE 1: PREMIUM SHOPPING
     * Prioritizes high customer ratings (80%) and premium price positioning (20%).
     */
    public Optional<ScoredProduct> selectPremiumProduct(List<Product> candidates) {
        List<ScoredProduct> ranked = rankProductsForMode(ShoppingMode.PREMIUM, candidates, null);
        return ranked.isEmpty() ? Optional.empty() : Optional.of(ranked.get(0));
    }

    /**
     * MODE 2: BUDGET SHOPPING
     * Selects the cheapest available product regardless of rating, using higher rating only to break price ties.
     */
    public Optional<ScoredProduct> selectBudgetProduct(List<Product> candidates) {
        List<ScoredProduct> ranked = rankProductsForMode(ShoppingMode.BUDGET, candidates, null);
        return ranked.isEmpty() ? Optional.empty() : Optional.of(ranked.get(0));
    }

    /**
     * MODE 3: BRAND PREFERENCE
     * Filters candidates strictly to the requested brand (case-insensitive) and ranks matches
     * using balanced scoring (60% rating, 40% price). Never falls back to another brand.
     */
    public Optional<ScoredProduct> selectBrandProduct(List<Product> candidates, String preferredBrand) {
        List<ScoredProduct> ranked = rankProductsForMode(ShoppingMode.BRAND, candidates, preferredBrand);
        return ranked.isEmpty() ? Optional.empty() : Optional.of(ranked.get(0));
    }

    /**
     * MODE 4: BALANCED SHOPPING
     * Uses balanced scoring (60% rating, 40% lower price preference).
     */
    public Optional<ScoredProduct> selectBalancedProduct(List<Product> candidates) {
        List<ScoredProduct> ranked = rankProductsForMode(ShoppingMode.BALANCED, candidates, null);
        return ranked.isEmpty() ? Optional.empty() : Optional.of(ranked.get(0));
    }

    /**
     * Dispatches selection to the appropriate shopping mode strategy.
     */
    public Optional<ScoredProduct> selectProductForMode(
            ShoppingMode mode,
            List<Product> candidates,
            String preferredBrand) {
        Objects.requireNonNull(mode, "ShoppingMode must not be null.");
        return switch (mode) {
            case PREMIUM -> selectPremiumProduct(candidates);
            case BUDGET -> selectBudgetProduct(candidates);
            case BRAND -> selectBrandProduct(candidates, preferredBrand);
            case BALANCED -> selectBalancedProduct(candidates);
        };
    }

    /**
     * Scores and ranks all eligible products according to the specified {@link ShoppingMode}.
     *
     * @param mode           active shopping mode
     * @param candidates     raw candidate products
     * @param preferredBrand target brand name (required when mode == BRAND)
     * @return ranked immutable list of ScoredProduct instances
     */
    public List<ScoredProduct> rankProductsForMode(
            ShoppingMode mode,
            List<Product> candidates,
            String preferredBrand) {
        Objects.requireNonNull(mode, "ShoppingMode must not be null.");

        List<Product> eligible = sanitizeProducts(candidates);
        if (eligible.isEmpty()) {
            return Collections.emptyList();
        }

        String normalizedBrand = preferredBrand == null ? "" : preferredBrand.trim();
        if (mode == ShoppingMode.BRAND) {
            if (normalizedBrand.isEmpty()) {
                return Collections.emptyList();
            }
            eligible = eligible.stream()
                    .filter(p -> p.getBrand() != null && p.getBrand().trim().equalsIgnoreCase(normalizedBrand))
                    .toList();
            if (eligible.isEmpty()) {
                return Collections.emptyList();
            }
        }

        double minPrice = eligible.stream().mapToDouble(Product::getPrice).min().orElse(0.0);
        double maxPrice = eligible.stream().mapToDouble(Product::getPrice).max().orElse(0.0);
        double priceRange = maxPrice - minPrice;

        List<ScoredProduct> scored = new ArrayList<>(eligible.size());
        for (Product product : eligible) {
            double rating = sanitizeRating(product.getRating());
            double ratingScore = (rating / MAX_RATING) * 100.0;
            double priceScore = computePriceScore(mode, product.getPrice(), minPrice, maxPrice, priceRange);
            double smartScore = switch (mode) {
                case PREMIUM -> (ratingScore * PREMIUM_RATING_WEIGHT) + (priceScore * PREMIUM_PRICE_WEIGHT);
                case BUDGET -> priceScore;
                case BRAND, BALANCED -> (ratingScore * BALANCED_RATING_WEIGHT) + (priceScore * BALANCED_PRICE_WEIGHT);
            };
            scored.add(new ScoredProduct(product, ratingScore, priceScore, smartScore, ""));
        }

        scored.sort(buildComparator(mode));

        List<ScoredProduct> finalized = new ArrayList<>(scored.size());
        for (int i = 0; i < scored.size(); i++) {
            ScoredProduct entry = scored.get(i);
            String reason = (i == 0)
                    ? buildWinnerReason(mode, entry, scored, normalizedBrand)
                    : String.format(Locale.ROOT, "Ranked #%d with Smart Score %.2f.", i + 1, entry.getSmartScore());
            finalized.add(new ScoredProduct(
                    entry.getProduct(),
                    entry.getRatingScore(),
                    entry.getPriceScore(),
                    entry.getSmartScore(),
                    reason));
        }

        return Collections.unmodifiableList(finalized);
    }

    /**
     * Ranks products using the default BALANCED mode (retained for backward compatibility).
     */
    public List<ScoredProduct> rankProducts(List<Product> candidates) {
        return rankProductsForMode(ShoppingMode.BALANCED, candidates, null);
    }

    /**
     * Selects the highest-ranked product in BALANCED mode (retained for backward compatibility).
     */
    public Optional<ScoredProduct> selectBestScoredProduct(List<Product> candidates) {
        return selectBalancedProduct(candidates);
    }

    /**
     * Selects the best product in BALANCED mode (retained for backward compatibility).
     */
    public Optional<Product> selectBestProduct(List<Product> candidates) {
        return selectBalancedProduct(candidates).map(ScoredProduct::getProduct);
    }

    private double computePriceScore(
            ShoppingMode mode,
            double price,
            double minPrice,
            double maxPrice,
            double priceRange) {
        if (priceRange <= 0.0) {
            return 100.0;
        }
        if (mode == ShoppingMode.PREMIUM) {
            return ((price - minPrice) / priceRange) * 100.0;
        }
        return ((maxPrice - price) / priceRange) * 100.0;
    }

    private Comparator<ScoredProduct> buildComparator(ShoppingMode mode) {
        if (mode == ShoppingMode.BUDGET) {
            return (a, b) -> {
                int priceCmp = Double.compare(a.getProduct().getPrice(), b.getProduct().getPrice());
                if (priceCmp != 0) {
                    return priceCmp;
                }
                int ratingCmp = Double.compare(
                        sanitizeRating(b.getProduct().getRating()),
                        sanitizeRating(a.getProduct().getRating()));
                if (ratingCmp != 0) {
                    return ratingCmp;
                }
                return Objects.toString(a.getProduct().getId(), "")
                        .compareTo(Objects.toString(b.getProduct().getId(), ""));
            };
        }

        return (a, b) -> {
            double scoreDiff = b.getSmartScore() - a.getSmartScore();
            if (Math.abs(scoreDiff) > SCORE_TIE_EPSILON) {
                return scoreDiff > 0 ? 1 : -1;
            }
            int ratingCmp = Double.compare(
                    sanitizeRating(b.getProduct().getRating()),
                    sanitizeRating(a.getProduct().getRating()));
            if (ratingCmp != 0) {
                return ratingCmp;
            }
            int priceCmp = Double.compare(a.getProduct().getPrice(), b.getProduct().getPrice());
            if (priceCmp != 0) {
                return priceCmp;
            }
            return Objects.toString(a.getProduct().getId(), "")
                    .compareTo(Objects.toString(b.getProduct().getId(), ""));
        };
    }

    private boolean isEligibleProduct(Product product) {
        if (product == null) {
            return false;
        }
        if (product.getId() == null || product.getId().isBlank()) {
            return false;
        }
        if (product.getName() == null || product.getName().isBlank()) {
            return false;
        }
        if (!product.isInStock()) {
            return false;
        }
        double price = product.getPrice();
        if (Double.isNaN(price) || Double.isInfinite(price) || price <= 0.0) {
            return false;
        }
        double rating = product.getRating();
        return !Double.isNaN(rating) && !Double.isInfinite(rating);
    }

    private double sanitizeRating(double rating) {
        if (Double.isNaN(rating) || Double.isInfinite(rating) || rating < 0.0) {
            return 0.0;
        }
        return Math.min(MAX_RATING, rating);
    }

    private String buildWinnerReason(
            ShoppingMode mode,
            ScoredProduct winner,
            List<ScoredProduct> ranked,
            String preferredBrand) {
        Product product = winner.getProduct();
        double rating = sanitizeRating(product.getRating());
        String priceText = formatMoney(product.getPrice());

        if (mode == ShoppingMode.BUDGET) {
            boolean tiedPrice = ranked.size() > 1
                    && Double.compare(product.getPrice(), ranked.get(1).getProduct().getPrice()) == 0;
            if (tiedPrice) {
                return String.format(
                        Locale.ROOT,
                        "Selected because it had the lowest available price (Rs. %s) and broke the price tie with a higher rating (%.1f/5).",
                        priceText,
                        rating);
            }
            return String.format(
                    Locale.ROOT,
                    "Selected because it had the lowest available price (Rs. %s).",
                    priceText);
        }

        if (mode == ShoppingMode.BRAND) {
            return String.format(
                    Locale.ROOT,
                    "Matches preferred brand '%s' and scored highest among matching products (Rating: %.1f/5, Price: Rs. %s, Smart Score: %.2f).",
                    preferredBrand,
                    rating,
                    priceText,
                    winner.getSmartScore());
        }

        if (mode == ShoppingMode.PREMIUM) {
            return String.format(
                    Locale.ROOT,
                    "Selected because of its high rating (%.1f/5) and competitive premium positioning (Smart Score: %.2f).",
                    rating,
                    winner.getSmartScore());
        }

        // BALANCED
        if (ranked.size() > 1) {
            ScoredProduct runnerUp = ranked.get(1);
            if (Math.abs(winner.getSmartScore() - runnerUp.getSmartScore()) <= SCORE_TIE_EPSILON) {
                if (Double.compare(rating, sanitizeRating(runnerUp.getProduct().getRating())) > 0) {
                    return String.format(
                            Locale.ROOT,
                            "Tied balanced score (%.2f); selected via higher customer rating (%.1f vs %.1f).",
                            winner.getSmartScore(),
                            rating,
                            sanitizeRating(runnerUp.getProduct().getRating()));
                }
                return String.format(
                        Locale.ROOT,
                        "Tied balanced score (%.2f) and rating; selected via lower price (Rs. %s vs Rs. %s).",
                        winner.getSmartScore(),
                        priceText,
                        formatMoney(runnerUp.getProduct().getPrice()));
            }
        }

        return String.format(
                Locale.ROOT,
                "Best balanced rating-price score (%.2f) combining customer rating (%.1f/5) and price (Rs. %s).",
                winner.getSmartScore(),
                rating,
                priceText);
    }

    private String formatMoney(double value) {
        if (value == Math.floor(value)) {
            return String.valueOf((long) value);
        }
        return String.format(Locale.ROOT, "%.2f", value);
    }
}
