package pe.upn.alanaspa.controller;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import pe.upn.alanaspa.service.DashboardService;

/** Dashboard del panel (HU15). Protegido por /api/admin/** (solo ADMIN). */
@RestController
@RequestMapping("/api/admin/dashboard")
public class AdminDashboardController {

    private final DashboardService service;

    public AdminDashboardController(DashboardService service) {
        this.service = service;
    }

    // GET /api/admin/dashboard?fecha=2026-11-13  (cualquier día de la semana; sin fecha = semana actual)
    @GetMapping
    public DashboardService.Dashboard ver(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        return service.semana(fecha);
    }
}
