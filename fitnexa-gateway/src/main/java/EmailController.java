package com.fitnexa;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

@Controller
@RequestMapping("/test")
public class EmailController {
    @GetMapping("/send")
    @ResponseBody
    public String send() {
        return "2222334435553";
    }


}
