package ru.expensetracker.receipt;

import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import ru.expensetracker.category.CategoryService;
import ru.expensetracker.security.CurrentUser;

import java.io.IOException;

@Controller
@RequestMapping("/receipts")
public class ReceiptWebController {

    private final ReceiptService receiptService;
    private final CategoryService categoryService;
    private final CurrentUser currentUser;

    public ReceiptWebController(ReceiptService receiptService, CategoryService categoryService, CurrentUser currentUser) {
        this.receiptService = receiptService;
        this.categoryService = categoryService;
        this.currentUser = currentUser;
    }

    @GetMapping
    public String list(@RequestParam(defaultValue = "0") int page, Model model) {
        model.addAttribute("page", receiptService.list(currentUser.id(), PageRequest.of(Math.max(page, 0), 20)));
        return "receipts/list";
    }

    @PostMapping
    public String upload(@RequestParam("file") MultipartFile file, RedirectAttributes redirect) throws IOException {
        try {
            Receipt r = receiptService.upload(currentUser.id(), file);
            return "redirect:/receipts/" + r.getId();
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("error", "receipt.badFile");
            return "redirect:/receipts";
        }
    }

    @GetMapping("/{id}")
    public String review(@PathVariable Long id, Model model) {
        Long uid = currentUser.id();
        Receipt receipt = receiptService.get(uid, id);
        model.addAttribute("receipt", receipt);
        model.addAttribute("receiptExpenses", receiptService.expensesOf(uid, id));
        model.addAttribute("form", ReceiptReviewForm.of(receipt));
        model.addAttribute("categories", categoryService.available(uid));
        return "receipts/review";
    }

    @GetMapping("/{id}/file")
    public ResponseEntity<Resource> file(@PathVariable Long id) {
        Long uid = currentUser.id();
        Receipt r = receiptService.get(uid, id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(r.getContentType()))
                .body(new FileSystemResource(receiptService.file(uid, id)));
    }

    @PostMapping("/{id}/confirm")
    public String confirm(@PathVariable Long id, @ModelAttribute("form") ReceiptReviewForm form,
                          RedirectAttributes redirect) {
        try {
            int count = receiptService.confirm(currentUser.id(), id, form).size();
            redirect.addFlashAttribute("success", "receipt.confirmed");
            redirect.addFlashAttribute("successArg", count);
            return "redirect:/expenses";
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("errorText", e.getMessage());
            return "redirect:/receipts/" + id;
        }
    }

    /** Отменить запись чека: расходы удаляются, чек снова можно исправить и записать. */
    @PostMapping("/{id}/unconfirm")
    public String unconfirm(@PathVariable Long id, RedirectAttributes redirect) {
        receiptService.unconfirm(currentUser.id(), id);
        redirect.addFlashAttribute("success", "receipt.unconfirmed");
        return "redirect:/receipts/" + id;
    }

    @PostMapping("/{id}/reprocess")
    public String reprocess(@PathVariable Long id) {
        receiptService.reprocess(currentUser.id(), id);
        return "redirect:/receipts/" + id;
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirect) {
        receiptService.delete(currentUser.id(), id);
        redirect.addFlashAttribute("success", "receipt.deleted");
        return "redirect:/receipts";
    }
}
