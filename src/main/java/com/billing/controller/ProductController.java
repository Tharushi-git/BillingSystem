package com.billing.controller;

import com.billing.model.Product;
import com.billing.repository.ProductRepository;
import com.billing.service.ImageStorageService;
import jakarta.validation.Valid;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/products")
public class ProductController {
    private final ProductRepository products;
    private final ImageStorageService images;

    public ProductController(ProductRepository products, ImageStorageService images) {
        this.products = products;
        this.images = images;
    }

    /** The form must never be able to set the id or the picture file name. */
    @InitBinder("product")
    public void initBinder(WebDataBinder binder) {
        binder.setDisallowedFields("id", "imageFile");
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("product", new Product());
        fillList(model);
        return "products";
    }

    @GetMapping("/{id}/edit")
    public String edit(@PathVariable Long id, Model model, RedirectAttributes flash) {
        Product product = products.findById(id).orElse(null);
        if (product == null) {
            flash.addFlashAttribute("error", "That item no longer exists.");
            return "redirect:/products";
        }
        model.addAttribute("product", product);
        fillList(model);
        return "products";
    }

    @PostMapping
    public String add(@Valid @ModelAttribute("product") Product product, BindingResult result,
                      @RequestParam(value = "image", required = false) MultipartFile image,
                      Model model, RedirectAttributes flash) {
        if (result.hasErrors()) {
            fillList(model);
            return "products";
        }
        try {
            product.setImageFile(images.save(image));
        } catch (IllegalArgumentException | IllegalStateException e) {
            model.addAttribute("error", e.getMessage());
            fillList(model);
            return "products";
        }
        products.save(product);
        flash.addFlashAttribute("message", product.getName() + " was added.");
        return "redirect:/products";
    }

    @PostMapping("/{id}")
    public String update(@PathVariable Long id,
                         @Valid @ModelAttribute("product") Product form, BindingResult result,
                         @RequestParam(value = "image", required = false) MultipartFile image,
                         @RequestParam(value = "removeImage", defaultValue = "false") boolean removeImage,
                         Model model, RedirectAttributes flash) {
        Product existing = products.findById(id).orElse(null);
        if (existing == null) {
            flash.addFlashAttribute("error", "That item no longer exists.");
            return "redirect:/products";
        }
        // Keep the page in "edit" mode if something below goes wrong.
        form.setId(id);
        form.setImageFile(existing.getImageFile());
        if (result.hasErrors()) {
            fillList(model);
            return "products";
        }

        String newFile;
        try {
            newFile = images.save(image);
        } catch (IllegalArgumentException | IllegalStateException e) {
            model.addAttribute("error", e.getMessage());
            fillList(model);
            return "products";
        }

        existing.setName(form.getName());
        existing.setCategory(form.getCategory());
        existing.setIcon(form.getIcon());
        existing.setPrice(form.getPrice());
        existing.setStock(form.getStock());
        if (newFile != null) {
            images.delete(existing.getImageFile());
            existing.setImageFile(newFile);
        } else if (removeImage) {
            images.delete(existing.getImageFile());
            existing.setImageFile(null);
        }
        products.save(existing);
        flash.addFlashAttribute("message", existing.getName() + " was updated.");
        return "redirect:/products";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes flash) {
        Product product = products.findById(id).orElse(null);
        if (product == null) {
            flash.addFlashAttribute("error", "That item no longer exists.");
            return "redirect:/products";
        }
        try {
            products.delete(product);
            images.delete(product.getImageFile());
            flash.addFlashAttribute("message", product.getName() + " was deleted.");
        } catch (DataAccessException e) {
            flash.addFlashAttribute("error", product.getName()
                    + " is already on a bill, so it cannot be deleted. Set its stock to 0 instead.");
        }
        return "redirect:/products";
    }

    private void fillList(Model model) {
        model.addAttribute("products", products.findAllByOrderByNameAsc());
        model.addAttribute("categories", products.findCategories());
    }
}
