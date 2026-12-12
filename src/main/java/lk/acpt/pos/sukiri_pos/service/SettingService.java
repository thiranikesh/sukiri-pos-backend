package lk.acpt.pos.sukiri_pos.service;

import lk.acpt.pos.sukiri_pos.dto.setting.SettingRequest;
import lk.acpt.pos.sukiri_pos.dto.setting.SettingResponse;
import lk.acpt.pos.sukiri_pos.entity.Setting;

public interface SettingService {

    SettingResponse get();

    SettingResponse update(SettingRequest request);

    /** The settings entity, for services that copy rates into orders. Creates defaults if missing. */
    Setting getCurrent();
}
