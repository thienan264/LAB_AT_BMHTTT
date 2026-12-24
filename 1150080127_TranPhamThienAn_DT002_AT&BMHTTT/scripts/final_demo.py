#!/usr/bin/env python3
"""Two local Java processes with physically separate persistent identities.
No peer is pre-trusted. Exchange only .cer files and confirm SPKI fingerprints in the UI.
"""
import argparse
import getpass
import os
from pathlib import Path
import signal
import subprocess
import sys
import time

ROOT = Path(__file__).resolve().parents[1]
parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument('action', choices=['init', 'run'])
parser.add_argument('--keys', type=Path, default=ROOT / '.local-keys' / 'final')
parser.add_argument('--alice-port', type=int, default=8081)
parser.add_argument('--bob-port', type=int, default=8082)
a = parser.parse_args()
a.keys = a.keys.resolve()
if not (1 <= a.alice_port <= 65535 and 1 <= a.bob_port <= 65535) or a.alice_port == a.bob_port:
    parser.error('Use two different valid ports.')
env = os.environ.copy()
if sys.platform == 'darwin':
    env['JAVA_HOME'] = subprocess.check_output(['/usr/libexec/java_home', '-v', '21'], text=True).strip()
    env['PATH'] = str(Path(env['JAVA_HOME']) / 'bin') + os.pathsep + env['PATH']
password = env.get('DEMO_KEYSTORE_PASSWORD') or getpass.getpass('Mật khẩu keystore (ít nhất 12 ký tự): ')
if len(password) < 12:
    sys.exit('Mật khẩu phải có ít nhất 12 ký tự.')
env['DEMO_KEYSTORE_PASSWORD'] = password
if a.action == 'init':
    if a.keys.exists() and any(a.keys.iterdir()):
        sys.exit('Đã có dữ liệu. Không thay khóa cũ. Dùng run hoặc một --keys mới.')
    if not os.environ.get('DEMO_KEYSTORE_PASSWORD') and password != getpass.getpass('Nhập lại mật khẩu: '):
        sys.exit('Mật khẩu không trùng.')
    a.keys.mkdir(parents=True, exist_ok=True)
    a.keys.chmod(0o700)
    for name in ('alice', 'bob'):
        folder = a.keys / name
        folder.mkdir(mode=0o700)
        subprocess.run(['keytool', '-genkeypair', '-alias', name, '-keyalg', 'RSA', '-keysize', '2048',
                        '-sigalg', 'SHA256withRSA', '-dname', 'CN=' + name, '-validity', '3650',
                        '-storetype', 'PKCS12', '-keystore', str(folder / (name + '.p12')),
                        '-storepass:env', 'DEMO_KEYSTORE_PASSWORD'], cwd=ROOT, env=env, check=True)
        (folder / (name + '.p12')).chmod(0o600)
        subprocess.run(['keytool', '-exportcert', '-rfc', '-alias', name,
                        '-keystore', str(folder / (name + '.p12')), '-storepass:env', 'DEMO_KEYSTORE_PASSWORD',
                        '-file', str(folder / (name + '.cer'))], cwd=ROOT, env=env, check=True)
    print('Đã tạo hai kho khóa riêng. Chưa trao đổi/chưa tin cậy public key đối tác.')
    print('Hai keystore dùng chung mật khẩu cho tiện demo; triển khai độc lập cần mật khẩu riêng.')
else:
    for name in ('alice', 'bob'):
        if not (a.keys / name / (name + '.p12')).is_file():
            sys.exit('Thiếu khóa ' + name + '. Chạy init với thư mục mới trước.')
        other = 'bob' if name == 'alice' else 'alice'
        if (a.keys / name / (other + '.p12')).exists():
            sys.exit('Kho vai trò có private key đối tác. Hãy kiểm tra cấu hình.')
    subprocess.run(['mvn', '-q', 'compile', 'dependency:build-classpath', '-Dmdep.outputFile=target/final-classpath.txt'], cwd=ROOT, env=env, check=True)
    cp = str(ROOT / 'target/classes') + os.pathsep + (ROOT / 'target/final-classpath.txt').read_text().strip()
    processes = []
    try:
        for name, role, port in [('alice', 'sender', a.alice_port), ('bob', 'receiver', a.bob_port)]:
            processes.append(subprocess.Popen(['java', '-Ddemo.keys=' + str(a.keys / name), '-Ddemo.role=' + role,
                '-Ddemo.alice.port='+str(a.alice_port), '-Ddemo.bob.port='+str(a.bob_port),
                '-cp', cp, 'vn.edu.atbm.mssv1150080127.web.WebServerApp', str(port)], cwd=ROOT, env=env))
        print(f'Alice: http://127.0.0.1:{a.alice_port}\nBob: http://127.0.0.1:{a.bob_port}\nCtrl+C để dừng cả hai.', flush=True)
        while all(p.poll() is None for p in processes):
            time.sleep(.3)
        if any(p.poll() not in (None, 0) for p in processes):
            raise RuntimeError('Một đầu không khởi động được hoặc đã dừng; xem lỗi phía trên.')
    except KeyboardInterrupt:
        pass
    finally:
        for p in processes:
            if p.poll() is None: p.send_signal(signal.SIGTERM)
        for p in processes:
            try: p.wait(timeout=10)
            except subprocess.TimeoutExpired: p.kill(); p.wait()
