package lk.acpt.pos.sukiri_pos.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import lk.acpt.pos.sukiri_pos.dto.setting.SettingRequest;
import lk.acpt.pos.sukiri_pos.dto.setting.SettingResponse;
import lk.acpt.pos.sukiri_pos.service.SettingService;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/settings")
@RequiredArgsConstructor
public class SettingController {

    private final SettingService settingService;

    @GetMapping
    public SettingResponse get() {
        return settingService.get();
    }

    @PutMapping
    public SettingResponse update(@Valid @RequestBody SettingRequest request) {
        return settingService.update(request);
    }
}
