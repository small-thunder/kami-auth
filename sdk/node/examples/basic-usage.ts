/** 最小示例：激活 → 启动心跳 → 业务校验 → 退出解绑。
 *
 *   npm run example
 *
 * 通过环境变量传入产品密钥：
 *   KAMI_SERVER  KAMI_PRODUCT_KEY  KAMI_PRODUCT_PUB_PEM  KAMI_PRODUCT_HMAC_B64  KAMI_CARD_NO
 */
import { Client, KamiAuthError } from '../src/index.js';

const env = process.env;

const client = new Client({
  serverUrl: env.KAMI_SERVER ?? 'http://127.0.0.1:9527',
  productKey: env.KAMI_PRODUCT_KEY ?? 'p_xxx',
  productPubKeyPem: env.KAMI_PRODUCT_PUB_PEM ?? '-----BEGIN PUBLIC KEY-----\n...\n-----END PUBLIC KEY-----',
  productHmacSecretB64: env.KAMI_PRODUCT_HMAC_B64 ?? 'PLEASE_REPLACE',
});

async function main() {
  console.log('[*] activating...');
  const sess = await client.activate({ cardNo: env.KAMI_CARD_NO ?? 'AAAA-BBBB-CCCC-DDDD' });
  console.log(`  ok. expireAt=${sess.expireAt} ttl=${sess.tokenTtl}s`);

  sess.startHeartbeatLoop(10, (e) => console.warn('hb err', e));
  try {
    for (let i = 0; i < 3; i++) {
      await new Promise((r) => setTimeout(r, 2000));
      const v = await sess.verify({ action: `step-${i}` });
      console.log(`[verify] remainTtl=${v.remainTtl} remainCount=${v.remainCount}`);
    }
  } catch (e) {
    if (e instanceof KamiAuthError) console.error('[!]', e.code, e.message);
    else throw e;
  } finally {
    await sess.unbind();
    console.log('[*] unbound, exit.');
  }
}

main();
