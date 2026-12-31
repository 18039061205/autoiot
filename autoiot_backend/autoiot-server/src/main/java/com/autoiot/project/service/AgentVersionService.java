package com.autoiot.project.service;

import java.net.URI;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.autoiot.common.*;
import com.autoiot.project.domain.*;
import com.autoiot.project.entity.*;
import com.autoiot.project.mapper.*;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AgentVersionService {
    private final AuAgentVersionMapper mapper;
    private final AuDeviceTypeMapper types;
    private final ProjectSupport support;
    private final ObjectMapper json = new ObjectMapper();

    public IPage<AgentVersionVO> page(AgentVersionQueryDTO query) {
        support.requireAdmin();
        var page = mapper.selectPage(new Page<AuAgentVersion>(PageBounds.pageNum(query.getPageNum()),
                PageBounds.pageSize(query.getPageSize())), new LambdaQueryWrapper<AuAgentVersion>()
                .like(query.getVersion() != null && !query.getVersion().isBlank(),
                        AuAgentVersion::getVersion, query.getVersion()).orderByDesc(AuAgentVersion::getId));
        Map<String, String> names = new HashMap<>();
        types.selectList(null).forEach(t -> names.put(t.getId().toString(), t.getDeviceTypeName()));
        return page.convert(row -> new AgentVersionVO(row.getId().toString(), row.getVersion(), ids(row),
                ids(row).stream().map(id -> names.getOrDefault(id, "已删除类型")).toList(),
                row.getUrl(), row.getRemark(), row.getCreatedTime()));
    }

    @Transactional(rollbackFor = Exception.class)
    public void create(AgentVersionSaveDTO dto) { save(null, dto); }

    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, AgentVersionSaveDTO dto) { save(id, dto); }

    private void save(Long id, AgentVersionSaveDTO dto) {
        support.requireAdmin();
        if (dto.getVersion() == null || dto.getVersion().length() > 32
                || !dto.getVersion().matches("(0|[1-9][0-9]*)[.](0|[1-9][0-9]*)[.](0|[1-9][0-9]*)")) {
            throw bad("版本号格式应为1.0.0");
        }
        try {
            URI uri = URI.create(dto.getUrl());
            if (!Set.of("http", "https").contains(uri.getScheme()) || uri.getHost() == null
                    || uri.getUserInfo() != null || dto.getUrl().length() > 2048) throw bad("安装包地址必须为HTTP或HTTPS地址");
        } catch (IllegalArgumentException | NullPointerException e) { throw bad("安装包地址必须为HTTP或HTTPS地址"); }
        if (dto.getRemark() != null && dto.getRemark().length() > 500) throw bad("备注最多500字符");
        if (dto.getDeviceTypeIds() == null || dto.getDeviceTypeIds().isEmpty()
                || dto.getDeviceTypeIds().size() > 100) throw bad("请选择1至100个设备类型");
        SortedSet<Long> selected = new TreeSet<>();
        try {
            for (String value : dto.getDeviceTypeIds()) {
                long parsed = Long.parseLong(value);
                if (parsed <= 0 || !Long.toString(parsed).equals(value)) throw bad("设备类型ID不正确");
                selected.add(parsed);
            }
        } catch (NumberFormatException e) { throw bad("设备类型ID不正确"); }
        // Serialize catalogue mutations against the same ordered type rows, including deletions.
        types.lockAll();
        for (Long typeId : selected) if (types.lockById(typeId) == null) throw bad("设备类型不存在");
        List<AuAgentVersion> current = mapper.lockAll();
        AuAgentVersion row = id == null ? new AuAgentVersion() : current.stream()
                .filter(v -> v.getId().equals(id)).findFirst()
                .orElseThrow(() -> new BusinessException(ResultCode.NOT_FOUND, "版本记录不存在"));
        Set<String> selectedIds = new LinkedHashSet<>(selected.stream().map(Object::toString).toList());
        for (AuAgentVersion other : current) {
            if (!Objects.equals(other.getId(), id) && dto.getVersion().equals(other.getVersion())
                    && ids(other).stream().anyMatch(selectedIds::contains)) throw new BusinessException(
                            ResultCode.CONFLICT, "该版本号已包含所选设备类型");
        }
        row.setVersion(dto.getVersion());
        try { row.setDeviceType(json.writeValueAsString(selectedIds)); }
        catch (Exception e) { throw new IllegalStateException("设备类型编码失败"); }
        row.setUrl(dto.getUrl());
        row.setRemark(dto.getRemark() == null || dto.getRemark().isBlank() ? null : dto.getRemark().trim());
        if (id == null) mapper.insert(row);
        else {
            int changed = mapper.update(row, new LambdaUpdateWrapper<AuAgentVersion>()
                    .eq(AuAgentVersion::getId, id).eq(AuAgentVersion::getLockVersion, row.getLockVersion())
                    .set(AuAgentVersion::getRemark, row.getRemark())
                    .set(AuAgentVersion::getLockVersion, row.getLockVersion() + 1));
            if (changed != 1) throw new BusinessException(ResultCode.CONFLICT, "版本记录已变更，请刷新");
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        support.requireAdmin();
        types.lockAll();
        if (mapper.lockAll().stream().noneMatch(row -> row.getId().equals(id))) {
            throw new BusinessException(ResultCode.NOT_FOUND, "版本记录不存在");
        }
        mapper.deleteById(id);
    }

    public void requireTypeUnused(Long id) {
        for (AuAgentVersion row : mapper.lockAll()) {
            if (ids(row).contains(id.toString())) throw new BusinessException(
                    ResultCode.DEVICE_TYPE_IN_USE, "设备类型已被版本使用，禁止删除");
        }
    }

    private List<String> ids(AuAgentVersion row) {
        try { return json.readValue(row.getDeviceType(), new TypeReference<List<String>>() {}); }
        catch (Exception e) { throw new IllegalStateException("设备类型数据无效"); }
    }
    private BusinessException bad(String message) { return new BusinessException(ResultCode.PARAM_ERROR, message); }
}
