package com.billing.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

@Entity
public class Product {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Enter the item name")
    private String name;

    @NotNull(message = "Enter a price")
    @DecimalMin(value = "0.01", message = "Price must be more than 0")
    @Column(precision = 12, scale = 2)
    private BigDecimal price;

    @NotNull(message = "Enter the stock quantity")
    @Min(value = 0, message = "Stock cannot be negative")
    private Integer stock;

    /** Group shown as a filter button on the Create bill page, e.g. "Fruits". */
    @Size(max = 60, message = "The category is too long")
    private String category;

    /** An emoji shown as the item's picture when no photo has been uploaded. */
    @Size(max = 16, message = "Use one emoji or a short symbol")
    private String icon;

    /** File name of an uploaded photo (kept in the uploads folder). */
    private String imageFile;

    public Product() { }

    public Product(String name, BigDecimal price, int stock) {
        this.name = name;
        this.price = price;
        this.stock = stock;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }
    public Integer getStock() { return stock; }
    public void setStock(Integer stock) { this.stock = stock; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getIcon() { return icon; }
    public void setIcon(String icon) { this.icon = icon; }
    public String getImageFile() { return imageFile; }
    public void setImageFile(String imageFile) { this.imageFile = imageFile; }

    /** Web address of the uploaded photo, or null when there is none. */
    public String getImageUrl() {
        return imageFile == null || imageFile.isBlank() ? null : "/uploads/" + imageFile;
    }

    /** The emoji to show when there is no photo. */
    public String getDisplayIcon() {
        return icon == null || icon.isBlank() ? "🛒" : icon;
    }
}
