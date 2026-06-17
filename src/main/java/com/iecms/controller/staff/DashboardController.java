package com.iecms.controller.staff;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/staff")
public class DashboardController {
    @GetMapping("dashboard")
    public String staffPage(Model model) {
        model.addAttribute("activePage", "staff-dashboard");
        model.addAttribute("pageTitle", "Tác vụ cá nhân trong ca");
        return "staff/staff_dashboard";
    }
}

                
                
                
                
                
                
                
                
            
        

        
            
        

        
            
        

        
            
        

        
            
        

        
            
        

        
            
        
            
        

        
            
        

        
            
        

        
            
        