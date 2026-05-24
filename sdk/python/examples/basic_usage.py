"""最小可运行示例：激活 + 启动心跳 + 业务校验 + 退出解绑。

使用方式：
1. 后台先创建一个产品，记录 productKey / pubKey PEM / hmac base64
2. 后台为该产品批量生成卡密，挑一张
3. 填好下面 4 个变量再运行。
"""
import os
import time

from kamiauth import Client, KamiAuthError

SERVER_URL = os.environ.get("KAMI_SERVER", "http://127.0.0.1:9527")
PRODUCT_KEY = os.environ.get("KAMI_PRODUCT_KEY", "p_xxx")
PRODUCT_PUB_KEY_PEM = os.environ.get("KAMI_PRODUCT_PUB_PEM", """-----BEGIN PUBLIC KEY-----
...
-----END PUBLIC KEY-----""")
PRODUCT_HMAC_B64 = os.environ.get("KAMI_PRODUCT_HMAC_B64", "PLEASE_REPLACE_WITH_BASE64_HMAC")

CARD_NO = os.environ.get("KAMI_CARD_NO", "AAAA-BBBB-CCCC-DDDD")


def main():
    client = Client(
        server_url=SERVER_URL,
        product_key=PRODUCT_KEY,
        product_pub_key_pem=PRODUCT_PUB_KEY_PEM,
        product_hmac_secret_b64=PRODUCT_HMAC_B64,
    )

    print("[*] activating ...")
    sess = client.activate(card_no=CARD_NO)
    print(f"  ok. expireAt={sess.expire_at} remain={sess.remain_count} ttl={sess.token_ttl}s")

    sess.start_heartbeat_loop(interval=10)

    try:
        for i in range(3):
            time.sleep(2)
            v = sess.verify(context={"action": f"step-{i}"})
            print(f"[verify] remainTtl={v.get('remainTtl')} remainCount={v.get('remainCount')}")
    except KamiAuthError as e:
        print(f"[!] biz error {e}")
    finally:
        sess.unbind()
        print("[*] unbound, exit.")


if __name__ == "__main__":
    main()
