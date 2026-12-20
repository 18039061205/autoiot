package com.autoiot.system.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.autoiot.system.domain.DictItemVO;
import com.autoiot.system.entity.AuDictItem;
import com.autoiot.system.mapper.AuDictItemMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class DictService {

    private final AuDictItemMapper dictItemMapper;

    public List<DictItemVO> items(String dictType) {
        return dictItemMapper.selectList(new LambdaQueryWrapper<AuDictItem>()
                        .eq(AuDictItem::getDictType, dictType)
                        .eq(AuDictItem::getStatus, 1)
                        .orderByAsc(AuDictItem::getSort))
                .stream()
                .map(this::toVO)
                .toList();
    }

    private DictItemVO toVO(AuDictItem item) {
        DictItemVO vo = new DictItemVO();
        vo.setDictType(item.getDictType());
        vo.setDictCode(item.getDictCode());
        vo.setDictName(item.getDictName());
        vo.setSort(item.getSort());
        return vo;
    }
}
