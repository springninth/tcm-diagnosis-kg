package org.blsys.zyzstp.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.blsys.zyzstp.model.DictItem;
import org.blsys.zyzstp.model.DictType;
import org.blsys.zyzstp.mapper.DictTypeMapper;
import org.blsys.zyzstp.mapper.DictItemMapper;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DictService {

    private final DictTypeMapper typeMapper;
    private final DictItemMapper itemMapper;
    private final Map<Long, DictType> fallbackTypes = new HashMap<>();
    private final Map<Long, DictItem> fallbackItems = new HashMap<>();
    private final AtomicLong typeIdGenerator = new AtomicLong(1000);
    private final AtomicLong itemIdGenerator = new AtomicLong(5000);

    @PostConstruct
    public void initFallbackData() {
        seedType("symptom_type", "症状类型", "维护望闻问切及寒热虚实等症状分类");
        seedType("syndrome_type", "证型分类", "维护中医证型分类");
        seedType("treatment_method", "治疗方法", "维护常用治法治则");
        seedType("user_role", "用户角色", "维护系统角色选项");

        seedItem("symptom_type", "望诊", "望诊", 1);
        seedItem("symptom_type", "问诊", "问诊", 2);
        seedItem("symptom_type", "闻诊", "闻诊", 3);
        seedItem("symptom_type", "切诊", "切诊", 4);

        seedItem("user_role", "ADMIN", "管理员", 1);
        seedItem("user_role", "DOCTOR", "医生", 2);
        seedItem("user_role", "TEACHER", "教师", 3);
        seedItem("user_role", "STUDENT", "学生", 4);
    }

    public List<DictType> getAllTypes() {
        try {
            return typeMapper.selectList(null);
        } catch (Exception e) {
            return fallbackTypes.values().stream()
                    .sorted(Comparator.comparing(DictType::getId))
                    .collect(Collectors.toList());
        }
    }

    public void addType(DictType type) {
        try {
            typeMapper.insert(type);
        } catch (Exception e) {
            type.setId(typeIdGenerator.getAndIncrement());
            if (type.getStatus() == null || type.getStatus().isBlank()) {
                type.setStatus("enabled");
            }
            fallbackTypes.put(type.getId(), copyType(type));
        }
    }

    public void updateType(DictType type) {
        try {
            typeMapper.updateById(type);
        } catch (Exception e) {
            DictType existing = fallbackTypes.get(type.getId());
            if (existing != null) {
                if (type.getCode() != null) existing.setCode(type.getCode());
                if (type.getName() != null) existing.setName(type.getName());
                if (type.getDescription() != null) existing.setDescription(type.getDescription());
                if (type.getStatus() != null) existing.setStatus(type.getStatus());
            }
        }
    }

    public void deleteType(Long id) {
        try {
            typeMapper.deleteById(id);
        } catch (Exception e) {
            DictType removed = fallbackTypes.remove(id);
            if (removed != null) {
                List<Long> itemIds = fallbackItems.values().stream()
                        .filter(item -> removed.getCode().equals(item.getDictCode()))
                        .map(DictItem::getId)
                        .collect(Collectors.toList());
                itemIds.forEach(fallbackItems::remove);
            }
        }
    }

    public List<DictItem> getItemsByType(String typeCode) {
        try {
            LambdaQueryWrapper<DictItem> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(DictItem::getDictCode, typeCode).orderByAsc(DictItem::getSort);
            return itemMapper.selectList(wrapper);
        } catch (Exception e) {
            return fallbackItems.values().stream()
                    .filter(item -> typeCode.equals(item.getDictCode()))
                    .sorted(Comparator.comparing(item -> item.getSort() == null ? 0 : item.getSort()))
                    .collect(Collectors.toList());
        }
    }

    public void addItem(DictItem item) {
        try {
            itemMapper.insert(item);
        } catch (Exception e) {
            item.setId(itemIdGenerator.getAndIncrement());
            if (item.getSort() == null) {
                item.setSort(getItemsByType(item.getDictCode()).size() + 1);
            }
            fallbackItems.put(item.getId(), copyItem(item));
        }
    }

    public void updateItem(DictItem item) {
        try {
            itemMapper.updateById(item);
        } catch (Exception e) {
            DictItem existing = fallbackItems.get(item.getId());
            if (existing != null) {
                if (item.getDictCode() != null) existing.setDictCode(item.getDictCode());
                if (item.getValue() != null) existing.setValue(item.getValue());
                if (item.getLabel() != null) existing.setLabel(item.getLabel());
                if (item.getSort() != null) existing.setSort(item.getSort());
            }
        }
    }

    public void deleteItem(Long id) {
        try {
            itemMapper.deleteById(id);
        } catch (Exception e) {
            fallbackItems.remove(id);
        }
    }

    private void seedType(String code, String name, String description) {
        DictType type = new DictType();
        type.setId(typeIdGenerator.getAndIncrement());
        type.setCode(code);
        type.setName(name);
        type.setDescription(description);
        type.setStatus("enabled");
        fallbackTypes.put(type.getId(), type);
    }

    private void seedItem(String dictCode, String value, String label, int sort) {
        DictItem item = new DictItem();
        item.setId(itemIdGenerator.getAndIncrement());
        item.setDictCode(dictCode);
        item.setValue(value);
        item.setLabel(label);
        item.setSort(sort);
        fallbackItems.put(item.getId(), item);
    }

    private DictType copyType(DictType source) {
        DictType target = new DictType();
        target.setId(source.getId());
        target.setCode(source.getCode());
        target.setName(source.getName());
        target.setDescription(source.getDescription());
        target.setStatus(source.getStatus());
        return target;
    }

    private DictItem copyItem(DictItem source) {
        DictItem target = new DictItem();
        target.setId(source.getId());
        target.setDictCode(source.getDictCode());
        target.setValue(source.getValue());
        target.setLabel(source.getLabel());
        target.setSort(source.getSort());
        return target;
    }
}
