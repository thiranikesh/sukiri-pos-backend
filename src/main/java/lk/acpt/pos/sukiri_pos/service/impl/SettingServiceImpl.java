package lk.acpt.pos.sukiri_pos.service.impl;

import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lk.acpt.pos.sukiri_pos.dto.setting.SettingRequest;
import lk.acpt.pos.sukiri_pos.dto.setting.SettingResponse;
import lk.acpt.pos.sukiri_pos.entity.Setting;
import lk.acpt.pos.sukiri_pos.repository.SettingRepository;
import lk.acpt.pos.sukiri_pos.service.SettingService;
import lk.acpt.pos.sukiri_pos.util.MoneyUtil;
import lk.acpt.pos.sukiri_pos.util.TextUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class SettingServiceImpl implements SettingService {

    private final SettingRepository settingRepository;
    private final ModelMapper modelMapper;

    @Override
    @Transactional
    public SettingResponse get() {
        return modelMapper.map(getCurrent(), SettingResponse.class);
    }

    @Override
    @Transactional
    public SettingResponse update(SettingRequest request) {
        Setting s = getCurrent();
        s.setHotelName(request.getHotelName().trim());
        s.setAddress(TextUtil.clean(request.getAddress()));
        s.setPhone(TextUtil.clean(request.getPhone()));
        s.setTaxRegistrationNo(TextUtil.clean(request.getTaxRegistrationNo()));
        s.setTaxName(request.getTaxName().trim());
        s.setTaxRate(MoneyUtil.scale(request.getTaxRate()));
        s.setServiceChargeRate(MoneyUtil.scale(request.getServiceChargeRate()));
        s.setDefaultDeliveryFee(MoneyUtil.scale(request.getDefaultDeliveryFee()));
        s.setBillFooter(TextUtil.clean(request.getBillFooter()));
        log.info("Settings updated: tax {}%, service charge {}%, delivery fee {}", s.getTaxRate(),
                s.getServiceChargeRate(), s.getDefaultDeliveryFee());
        return modelMapper.map(s, SettingResponse.class);
    }

    @Override
    @Transactional
    public Setting getCurrent() {
        return settingRepository.findFirstByOrderByIdAsc().orElseGet(() -> {
            Setting s = new Setting();
            s.setHotelName("Sukiri Hotel");
            s.setTaxName("VAT");
            s.setTaxRate(MoneyUtil.ZERO);
            s.setServiceChargeRate(MoneyUtil.ZERO);
            s.setDefaultDeliveryFee(MoneyUtil.ZERO);
            s.setBillFooter("Thank you! Come again.");
            return settingRepository.save(s);
        });
    }
}
