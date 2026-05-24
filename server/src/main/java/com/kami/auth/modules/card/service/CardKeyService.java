package com.kami.auth.modules.card.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.kami.auth.common.BizException;
import com.kami.auth.common.ErrorCode;
import com.kami.auth.modules.card.dto.CardBatchCreateRequest;
import com.kami.auth.modules.card.dto.CardVO;
import com.kami.auth.modules.card.entity.CardKey;
import com.kami.auth.modules.card.mapper.CardKeyMapper;
import com.kami.auth.modules.product.entity.Product;
import com.kami.auth.modules.product.mapper.ProductMapper;
import com.kami.auth.modules.product.service.ProductService;
import com.kami.auth.security.CryptoUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CardKeyService {

    private static final char[] ALPHABET =
            "ABCDEFGHJKLMNPQRSTUVWXYZ23456789".toCharArray(); // 去掉易混字符

    private final CardKeyMapper mapper;
    private final ProductService productService;
    private final ProductMapper productMapper;
    private final SecureRandom sr = new SecureRandom();

    @Transactional
    public List<CardVO> batchCreate(CardBatchCreateRequest req, Long operatorId) {
        Product product = productService.getOrThrow(req.getProductId());
        if (product.getStatus() != null && product.getStatus() == 0) {
            throw new BizException(ErrorCode.PRODUCT_DISABLED);
        }
        validateType(req);

        String batch = req.getBatchNo();
        if (batch == null || batch.isBlank()) {
            batch = "B" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        }

        List<CardKey> rows = new ArrayList<>(req.getCount());
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < req.getCount(); i++) {
            String no;
            int retry = 0;
            do {
                no = generateCardNo(req.getCardLength());
                if (++retry > 8) throw new BizException(ErrorCode.SYSTEM_ERROR, "卡号生成冲突，请重试");
            } while (!seen.add(no));

            CardKey c = new CardKey();
            c.setProductId(product.getId());
            c.setCardNo(no);
            c.setCardHash(CryptoUtils.sha256Hex(no));
            c.setCardType(req.getCardType());
            c.setDuration(req.getDuration() == null ? 0 : req.getDuration());
            c.setTotalCount(req.getTotalCount() == null ? 0 : req.getTotalCount());
            c.setUsedCount(0);
            c.setStatus(CardKey.STATUS_INACTIVE);
            c.setBatchNo(batch);
            c.setRemark(req.getRemark());
            c.setCreatedBy(operatorId);
            rows.add(c);
        }
        // 批量插入：MyBatis-Plus 默认逐条 insert；schema 有 uk_card_hash 兜底
        for (CardKey r : rows) mapper.insert(r);
        return rows.stream().map(c -> toVO(c, product.getName())).collect(Collectors.toList());
    }

    private void validateType(CardBatchCreateRequest req) {
        switch (req.getCardType()) {
            case CardKey.TYPE_DURATION -> {
                if (req.getDuration() == null || req.getDuration() <= 0)
                    throw new BizException(ErrorCode.PARAM_INVALID, "时长卡 duration 必须 > 0");
            }
            case CardKey.TYPE_COUNT -> {
                if (req.getTotalCount() == null || req.getTotalCount() <= 0)
                    throw new BizException(ErrorCode.PARAM_INVALID, "次数卡 totalCount 必须 > 0");
            }
            case CardKey.TYPE_UNLIMITED -> { /* ok */ }
            default -> throw new BizException(ErrorCode.PARAM_INVALID, "未知卡类型");
        }
    }

    private String generateCardNo(int length) {
        StringBuilder sb = new StringBuilder(length + length / 4);
        for (int i = 0; i < length; i++) {
            if (i > 0 && i % 4 == 0) sb.append('-');
            sb.append(ALPHABET[sr.nextInt(ALPHABET.length)]);
        }
        return sb.toString();
    }

    public IPage<CardVO> page(long page, long size, Long productId, String batchNo,
                              Byte status, Byte cardType, String keyword) {
        LambdaQueryWrapper<CardKey> q = new LambdaQueryWrapper<>();
        if (productId != null) q.eq(CardKey::getProductId, productId);
        if (batchNo != null && !batchNo.isBlank()) q.eq(CardKey::getBatchNo, batchNo);
        if (status != null) q.eq(CardKey::getStatus, status);
        if (cardType != null) q.eq(CardKey::getCardType, cardType);
        if (keyword != null && !keyword.isBlank()) q.like(CardKey::getCardNo, keyword);
        q.orderByDesc(CardKey::getId);
        IPage<CardKey> pp = mapper.selectPage(new Page<>(page, size), q);

        // 一次性查产品名（小数据量场景够用）
        Map<Long, String> nameMap = new HashMap<>();
        for (CardKey c : pp.getRecords()) nameMap.putIfAbsent(c.getProductId(), null);
        if (!nameMap.isEmpty()) {
            productMapper.selectBatchIds(nameMap.keySet())
                    .forEach(p -> nameMap.put(p.getId(), p.getName()));
        }
        return pp.convert(c -> toVO(c, nameMap.get(c.getProductId())));
    }

    public CardKey getOrThrow(Long id) {
        CardKey c = mapper.selectById(id);
        if (c == null) throw new BizException(ErrorCode.CARD_NOT_FOUND);
        return c;
    }

    public CardKey getByHashOrThrow(String hash) {
        CardKey c = mapper.selectOne(new LambdaQueryWrapper<CardKey>()
                .eq(CardKey::getCardHash, hash));
        if (c == null) throw new BizException(ErrorCode.CARD_NOT_FOUND);
        return c;
    }

    @Transactional
    public int batchDisable(List<Long> ids) {
        if (ids == null || ids.isEmpty()) return 0;
        int n = 0;
        for (Long id : ids) {
            CardKey c = mapper.selectById(id);
            if (c == null) continue;
            c.setStatus(CardKey.STATUS_DISABLED);
            mapper.updateById(c);
            n++;
        }
        return n;
    }

    @Transactional
    public int batchEnable(List<Long> ids) {
        int n = 0;
        for (Long id : ids) {
            CardKey c = mapper.selectById(id);
            if (c == null) continue;
            // 已激活的恢复为 active；未激活的恢复为 inactive
            if (c.getStatus() == CardKey.STATUS_DISABLED) {
                c.setStatus(c.getActivatedAt() == null ? CardKey.STATUS_INACTIVE : CardKey.STATUS_ACTIVE);
                mapper.updateById(c);
                n++;
            }
        }
        return n;
    }

    @Transactional
    public int batchExtend(List<Long> ids, int seconds) {
        if (seconds <= 0) throw new BizException(ErrorCode.PARAM_INVALID, "续期秒数必须 > 0");
        int n = 0;
        for (Long id : ids) {
            CardKey c = mapper.selectById(id);
            if (c == null || c.getCardType() != CardKey.TYPE_DURATION) continue;
            LocalDateTime base = c.getExpireAt() != null && c.getExpireAt().isAfter(LocalDateTime.now())
                    ? c.getExpireAt() : LocalDateTime.now();
            c.setExpireAt(base.plusSeconds(seconds));
            c.setDuration(c.getDuration() + seconds);
            if (c.getStatus() == CardKey.STATUS_EXPIRED) c.setStatus(CardKey.STATUS_ACTIVE);
            mapper.updateById(c);
            n++;
        }
        return n;
    }

    @Transactional
    public void delete(Long id) {
        getOrThrow(id);
        mapper.deleteById(id);
    }

    public CardVO toVO(CardKey c, String productName) {
        return CardVO.builder()
                .id(c.getId()).productId(c.getProductId()).productName(productName)
                .cardNo(c.getCardNo()).cardType(c.getCardType())
                .duration(c.getDuration()).totalCount(c.getTotalCount())
                .usedCount(c.getUsedCount()).status(c.getStatus())
                .activatedAt(c.getActivatedAt()).expireAt(c.getExpireAt())
                .batchNo(c.getBatchNo()).remark(c.getRemark())
                .createdAt(c.getCreatedAt())
                .build();
    }

    public CardKeyMapper mapper() { return mapper; }
}
