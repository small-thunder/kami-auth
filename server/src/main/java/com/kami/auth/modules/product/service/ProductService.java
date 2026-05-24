package com.kami.auth.modules.product.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.kami.auth.common.BizException;
import com.kami.auth.common.ErrorCode;
import com.kami.auth.modules.product.dto.ProductCreateRequest;
import com.kami.auth.modules.product.dto.ProductUpdateRequest;
import com.kami.auth.modules.product.dto.ProductVO;
import com.kami.auth.modules.product.entity.Product;
import com.kami.auth.modules.product.mapper.ProductMapper;
import com.kami.auth.security.CryptoUtils;
import com.kami.auth.security.DbCipher;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductMapper mapper;
    private final DbCipher dbCipher;
    private final SecureRandom sr = new SecureRandom();

    @Transactional
    public ProductVO create(ProductCreateRequest req, Long operatorId) {
        Product p = new Product();
        p.setName(req.getName());
        p.setDescription(req.getDescription());
        p.setVersion(req.getVersion());
        p.setMinSdkVersion(req.getMinSdkVersion());
        p.setMaxDevicePerCard(req.getMaxDevicePerCard());
        p.setHeartbeatInterval(req.getHeartbeatInterval());
        p.setOfflineTimeout(req.getOfflineTimeout());
        p.setAutoUnbindTimeout(req.getAutoUnbindTimeout());
        p.setRemark(req.getRemark());
        p.setStatus((byte) 1);
        p.setCreatedBy(operatorId);
        p.setProductKey("p_" + UUID.randomUUID().toString().replace("-", "").substring(0, 24));

        // 自动生成 RSA + HMAC，私钥/HMAC 用 master-key 加密落库
        CryptoUtils.RsaKeyPair kp = CryptoUtils.generateRsaKeyPair(2048);
        p.setRsaPubKey(kp.publicPem());
        p.setRsaPrivKey(dbCipher.encrypt(kp.privatePem()));

        byte[] hmac = new byte[32];
        sr.nextBytes(hmac);
        p.setHmacSecret(dbCipher.encrypt(CryptoUtils.base64Encode(hmac)));

        mapper.insert(p);
        return toVO(p);
    }

    public IPage<ProductVO> page(long page, long size, String keyword, Byte status) {
        LambdaQueryWrapper<Product> q = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) {
            q.and(w -> w.like(Product::getName, keyword)
                    .or().like(Product::getProductKey, keyword));
        }
        if (status != null) q.eq(Product::getStatus, status);
        q.orderByDesc(Product::getId);
        IPage<Product> pp = mapper.selectPage(new Page<>(page, size), q);
        return pp.convert(this::toVO);
    }

    public ProductVO get(Long id) {
        return toVO(getOrThrow(id));
    }

    public Product getOrThrow(Long id) {
        Product p = mapper.selectById(id);
        if (p == null) throw new BizException(ErrorCode.PRODUCT_NOT_FOUND);
        return p;
    }

    public Product getByKeyOrThrow(String productKey) {
        Product p = mapper.selectOne(new LambdaQueryWrapper<Product>()
                .eq(Product::getProductKey, productKey));
        if (p == null) throw new BizException(ErrorCode.PRODUCT_NOT_FOUND);
        return p;
    }

    @Transactional
    public ProductVO update(Long id, ProductUpdateRequest req) {
        Product p = getOrThrow(id);
        if (req.getName() != null) p.setName(req.getName());
        if (req.getDescription() != null) p.setDescription(req.getDescription());
        if (req.getVersion() != null) p.setVersion(req.getVersion());
        if (req.getMinSdkVersion() != null) p.setMinSdkVersion(req.getMinSdkVersion());
        if (req.getMaxDevicePerCard() != null) p.setMaxDevicePerCard(req.getMaxDevicePerCard());
        if (req.getHeartbeatInterval() != null) p.setHeartbeatInterval(req.getHeartbeatInterval());
        if (req.getOfflineTimeout() != null) p.setOfflineTimeout(req.getOfflineTimeout());
        if (req.getAutoUnbindTimeout() != null) p.setAutoUnbindTimeout(req.getAutoUnbindTimeout());
        if (req.getStatus() != null) p.setStatus(req.getStatus());
        if (req.getRemark() != null) p.setRemark(req.getRemark());
        mapper.updateById(p);
        return toVO(p);
    }

    @Transactional
    public ProductVO rotateKeys(Long id) {
        Product p = getOrThrow(id);
        CryptoUtils.RsaKeyPair kp = CryptoUtils.generateRsaKeyPair(2048);
        p.setRsaPubKey(kp.publicPem());
        p.setRsaPrivKey(dbCipher.encrypt(kp.privatePem()));
        byte[] hmac = new byte[32];
        sr.nextBytes(hmac);
        p.setHmacSecret(dbCipher.encrypt(CryptoUtils.base64Encode(hmac)));
        mapper.updateById(p);
        return toVO(p);
    }

    public void delete(Long id) {
        getOrThrow(id);
        mapper.deleteById(id);
    }

    /** 取 product 解密后的 HMAC 原始 base64 字符串 */
    public String decryptHmacSecret(Product p) {
        return dbCipher.decrypt(p.getHmacSecret());
    }

    public String decryptPrivKey(Product p) {
        return dbCipher.decrypt(p.getRsaPrivKey());
    }

    public ProductVO toVO(Product p) {
        return ProductVO.builder()
                .id(p.getId()).productKey(p.getProductKey()).name(p.getName())
                .description(p.getDescription()).version(p.getVersion())
                .minSdkVersion(p.getMinSdkVersion()).rsaPubKey(p.getRsaPubKey())
                .maxDevicePerCard(p.getMaxDevicePerCard())
                .heartbeatInterval(p.getHeartbeatInterval())
                .offlineTimeout(p.getOfflineTimeout())
                .autoUnbindTimeout(p.getAutoUnbindTimeout())
                .status(p.getStatus()).remark(p.getRemark())
                .createdAt(p.getCreatedAt()).updatedAt(p.getUpdatedAt())
                .build();
    }
}
