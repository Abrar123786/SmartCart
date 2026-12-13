package com.smartcart.models;

/**
 * Domain model representing a grocery product listed on SmartCart.
 */
public class Product {

    private String id;
    private String name;
    private String brand;
    private double price;
    private double originalPrice;
    private double rating;
    private int reviewCount;
    private String weight;
    private boolean inStock = true;

    public Product() {
    }

    public Product(String id, String name, String brand, double price, double rating, String weight) {
        this(id, name, brand, price, 0.0, rating, 0, weight, true);
    }

    public Product(
            String id,
            String name,
            String brand,
            double price,
            double originalPrice,
            double rating,
            int reviewCount,
            String weight) {
        this(id, name, brand, price, originalPrice, rating, reviewCount, weight, true);
    }

    public Product(
            String id,
            String name,
            String brand,
            double price,
            double originalPrice,
            double rating,
            int reviewCount,
            String weight,
            boolean inStock) {
        this.id = id;
        this.name = name;
        this.brand = brand;
        this.price = price;
        this.originalPrice = originalPrice;
        this.rating = rating;
        this.reviewCount = reviewCount;
        this.weight = weight;
        this.inStock = inStock;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getBrand() {
        return brand;
    }

    public void setBrand(String brand) {
        this.brand = brand;
    }

    public double getPrice() {
        return price;
    }

    public void setPrice(double price) {
        this.price = price;
    }

    public double getOriginalPrice() {
        return originalPrice;
    }

    public void setOriginalPrice(double originalPrice) {
        this.originalPrice = originalPrice;
    }

    public double getRating() {
        return rating;
    }

    public void setRating(double rating) {
        this.rating = rating;
    }

    public int getReviewCount() {
        return reviewCount;
    }

    public void setReviewCount(int reviewCount) {
        this.reviewCount = reviewCount;
    }

    public String getWeight() {
        return weight;
    }

    public void setWeight(String weight) {
        this.weight = weight;
    }

    public boolean isInStock() {
        return inStock;
    }

    public void setInStock(boolean inStock) {
        this.inStock = inStock;
    }

    @Override
    public String toString() {
        return "Product{"
                + "id='" + id + '\''
                + ", name='" + name + '\''
                + ", brand='" + brand + '\''
                + ", price=" + price
                + ", originalPrice=" + originalPrice
                + ", rating=" + rating
                + ", reviewCount=" + reviewCount
                + ", weight='" + weight + '\''
                + ", inStock=" + inStock
                + '}';
    }
}
