// ===========================
// 🔗 SecureChat E2EE (ECDH + AES-GCM) + Keychain + Backup/Restore
// ===========================

let ws;
let keyPair;
let sharedKey;
let currentPeer = null;
let username;

// Cache avatar để giảm gọi API
const avatarCache = {};

// ===========================
// 🔧 Base64URL utils
// ===========================
function toB64(bytes) {
  return btoa(String.fromCharCode(...bytes))
    .replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/g, "");
}
function fromB64(b64url) {
  const b64 = b64url.replace(/-/g, "+").replace(/_/g, "/") + "===".slice((b64url.length + 3) % 4);
  const bin = atob(b64);
  return new Uint8Array([...bin].map(c => c.charCodeAt(0)));
}

// ===========================
// 💾 Lưu & nạp khóa ECDH (Safe key ID để tránh lỗi tiếng Việt)
// ===========================
function safeKeyId(user) {
  return "keypair:" + encodeURIComponent(user);
}

async function saveKeyPair(keyPair) {
  const pub = await crypto.subtle.exportKey("jwk", keyPair.publicKey);
  const priv = await crypto.subtle.exportKey("jwk", keyPair.privateKey);
  localStorage.setItem(safeKeyId(username), JSON.stringify({ pub, priv }));
}

async function loadKeyPair() {
  const data = localStorage.getItem(safeKeyId(username));
  if (!data) return null;
  try {
    const { pub, priv } = JSON.parse(data);
    const publicKey = await crypto.subtle.importKey("jwk", pub, { name: "ECDH", namedCurve: "P-256" }, true, []);
    const privateKey = await crypto.subtle.importKey("jwk", priv, { name: "ECDH", namedCurve: "P-256" }, true, ["deriveKey"]);
    return { publicKey, privateKey };
  } catch (e) {
    console.warn("⚠️ Không thể nạp khóa ECDH cũ:", e);
    return null;
  }
}

// ===========================
// 🧩 Keychain lưu theo peer
// ===========================
function kcKey(peer) { return `kc:${username}:${peer}`; }

function loadKeychain(peer) {
  const raw = localStorage.getItem(kcKey(peer));
  return raw ? JSON.parse(raw) : [];
}

function saveKeychain(peer, arr) {
  localStorage.setItem(kcKey(peer), JSON.stringify(arr));
}

async function importAesFromB64(b64) {
  const raw = fromB64(b64);
  return crypto.subtle.importKey("raw", raw, { name: "AES-GCM" }, false, ["encrypt", "decrypt"]);
}

async function exportAesToB64(key) {
  const raw = new Uint8Array(await crypto.subtle.exportKey("raw", key));
  return toB64(raw);
}

async function computeKeyFp(key) {
  const raw = new Uint8Array(await crypto.subtle.exportKey("raw", key));
  const hash = new Uint8Array(await crypto.subtle.digest("SHA-256", raw));
  return toB64(hash.slice(0, 16));
}

async function getKeyByFp(peer, fp) {
  const kc = loadKeychain(peer);
  const found = kc.find(k => k.fp === fp);
  return found ? importAesFromB64(found.keyB64) : null;
}

// ===========================
// ⚙️ WebSocket Connection
// ===========================
window.startChat = async function (userFromLogin) {
  username = userFromLogin;
  if (!username) return alert("❗ Nhập tên người dùng hợp lệ");

  keyPair = await loadKeyPair();
  if (!keyPair) {
    keyPair = await crypto.subtle.generateKey({ name: "ECDH", namedCurve: "P-256" }, true, ["deriveKey"]);
    await saveKeyPair(keyPair);
  }

  const myPub = await crypto.subtle.exportKey("jwk", keyPair.publicKey);
  ws = new WebSocket("ws://localhost:8080/ws/chat");

  ws.onopen = () => {
    ws.send(JSON.stringify({ type: "hello", username }));
    ws.send(JSON.stringify({ type: "pubkey", username, data: myPub }));
  };

  ws.onmessage = handleMessage;
  ws.onclose  = () => addSystemMessage("⚠️ Mất kết nối với máy chủ.");
  ws.onerror  = (e) => console.error("❌ WebSocket error:", e);
};

// ===========================
// 🔑 Derive Shared Key
// ===========================
async function deriveSharedKey(peerJwk, peerUsername) {
  try {
    const peerPublicKey = await crypto.subtle.importKey("jwk", peerJwk, { name: "ECDH", namedCurve: "P-256" }, true, []);
    const aes = await crypto.subtle.deriveKey(
      { name: "ECDH", public: peerPublicKey },
      keyPair.privateKey,
      { name: "AES-GCM", length: 256 },
      true,
      ["encrypt", "decrypt"]
    );

    const fp = await computeKeyFp(aes);
    const key64 = await exportAesToB64(aes);
    const kc = loadKeychain(peerUsername);
    if (!kc.some(k => k.fp === fp)) {
      kc.push({ fp, keyB64: key64, createdAt: Date.now() });
      saveKeychain(peerUsername, kc);
    }

    if (peerUsername === currentPeer) sharedKey = aes;
    return fp;
  } catch (err) {
    console.error("❌ deriveSharedKey error:", err);
  }
}

// ===========================
// 🔒 Encrypt / Decrypt
// ===========================
async function encryptWith(key, msg) {
  const iv = crypto.getRandomValues(new Uint8Array(12));
  const cipher = await crypto.subtle.encrypt({ name: "AES-GCM", iv }, key, new TextEncoder().encode(msg));
  return { iv: Array.from(iv), ciphertext: Array.from(new Uint8Array(cipher)) };
}

async function decryptWith(key, ivArr, cipherArr) {
  const iv = new Uint8Array(ivArr);
  const data = new Uint8Array(cipherArr);
  const plain = await crypto.subtle.decrypt({ name: "AES-GCM", iv }, key, data);
  return new TextDecoder().decode(plain);
}

// ===========================
// 👤 Helper: lấy avatar theo username (cache)
// ===========================
async function getAvatar(username) {
  if (avatarCache[username]) return avatarCache[username];
  try {
    const res = await fetch(`http://localhost:8080/api/users/${encodeURIComponent(username)}/profile`);
    const profile = res.ok ? await res.json() : {};
    const url = profile.avatarUrl || `https://api.dicebear.com/8.x/avataaars/svg?seed=${encodeURIComponent(username)}`;
    avatarCache[username] = url;
    return url;
  } catch {
    const url = `https://api.dicebear.com/8.x/avataaars/svg?seed=${encodeURIComponent(username)}`;
    avatarCache[username] = url;
    return url;
  }
}

// ===========================
// 📩 Handle WS Messages
// ===========================
async function handleMessage(event) {
  const msg = JSON.parse(event.data);
  if (msg.type === "hello-ack") return;

  if (msg.type === "pubkey" && msg.username !== username) {
    if (keyPair?.privateKey) await deriveSharedKey(msg.data, msg.username);
    return;
  }

  if (msg.type === "cipher") {
    const sender = msg.sender || "Đối phương";
    const peer = (sender === username) ? currentPeer : sender;

    const tryDecrypt = async (attempt = 1) => {
      try {
        let key = null;
        if (msg.keyFp) key = await getKeyByFp(peer, msg.keyFp);
        if (!key && sharedKey) key = sharedKey;
        if (!key) throw new Error("Không tìm thấy khóa để giải mã");

        const text = await decryptWith(key, msg.iv, msg.ciphertext);
        addMessage(sender, text);
      } catch (e) {
        if (attempt < 3) setTimeout(() => tryDecrypt(attempt + 1), 700);
        else addMessage(sender, "[Tin nhắn mã hóa cũ - khóa chưa sẵn sàng]");
      }
    };
    tryDecrypt();
    return;
  }

  if (msg.type === "user-online") {
    addSystemMessage(`🟢 ${msg.username} vừa online`);
    window.refreshOnlineListRealtime?.();
  }
  if (msg.type === "user-offline") {
    addSystemMessage(`🔴 ${msg.username} vừa rời khỏi`);
    window.refreshOnlineListRealtime?.();
  }
}

// ===========================
// 📨 Send Message
// ===========================
window.sendMessage = async function () {
  const msg = document.getElementById("msg").value.trim();
  const receiver = document.getElementById("receiver").value.trim();
  if (!msg || !receiver) return alert("⚠️ Nhập nội dung và người nhận");

  currentPeer = receiver;
  let kc = loadKeychain(receiver);
  let key = null, fp = null;

  if (kc.length) {
    const last = kc[kc.length - 1];
    key = await importAesFromB64(last.keyB64);
    fp = last.fp;
  } else if (sharedKey) {
    key = sharedKey;
    fp = await computeKeyFp(sharedKey);
  } else {
    return alert("⏳ Chưa có khóa chung với đối phương.");
  }

  const payload = await encryptWith(key, msg);
  ws.send(JSON.stringify({ type: "cipher", sender: username, receiver, keyFp: fp, ...payload }));

  addMessage("Tôi", msg);
  document.getElementById("msg").value = "";
};

// ===========================
// 💬 Hiển thị tin nhắn (CHỈ avatar của đối phương)
// ===========================
async function addMessage(sender, text) {
  const list = document.getElementById("messages");
  const div = document.createElement("div");
  const isMine = sender === "Tôi" || sender === username;
  div.classList.add("chat-message", isMine ? "me" : "other");

  // Chỉ render avatar khi là tin nhắn của đối phương
  let avatarHtml = "";
  if (!isMine) {
    const url = await getAvatar(sender);
    avatarHtml = `<img src="${url}" class="msg-avatar" alt="${sender}">`;
  }

  div.innerHTML = `
    ${avatarHtml}
    <div class="bubble">
      ${!isMine ? `<span class="sender">${sender}</span>` : ""}
      <span class="text">${text}</span>
    </div>
  `;
  list.appendChild(div);
  list.scrollTop = list.scrollHeight;
}

// ===========================
// 📜 Load lịch sử chat (CHỈ avatar của đối phương)
// ===========================
window.loadChatHistory = async function (sender, receiver) {
  try {
    currentPeer = receiver;
    const res = await fetch(`http://localhost:8080/api/messages?sender=${encodeURIComponent(sender)}&receiver=${encodeURIComponent(receiver)}`);
    if (!res.ok) throw new Error("Không thể tải lịch sử chat");
    let messages = await res.json();
    if (typeof messages === "string") messages = JSON.parse(messages);

    const list = document.getElementById("messages");
    list.innerHTML = "";

    for (const m of messages) {
      let text = "[Tin nhắn mã hóa cũ - khóa không khớp]";
      try {
        const cipherArr = JSON.parse(m.content);
        const ivArr = JSON.parse(m.iv);
        let key = null;
        if (m.keyFp) key = await getKeyByFp(receiver, m.keyFp);
        if (!key && sharedKey) key = sharedKey;
        if (key) text = await decryptWith(key, ivArr, cipherArr);
      } catch {}

      const isMine = m.sender === sender;

      let avatarHtml = "";
      if (!isMine) {
        const url = await getAvatar(m.sender);
        avatarHtml = `<img src="${url}" class="msg-avatar" alt="${m.sender}">`;
      }

      const div = document.createElement("div");
      div.classList.add("chat-message", isMine ? "me" : "other");
      div.innerHTML = `
        ${avatarHtml}
        <div class="bubble">
          ${!isMine ? `<span class="sender">${m.sender}</span>` : ""}
          <span class="text">${text}</span>
        </div>
      `;
      list.appendChild(div);
    }
    list.scrollTop = list.scrollHeight;
  } catch (err) {
    console.error("❌ loadChatHistory:", err);
  }
};

// ===========================
// 📞 Mở chat
// ===========================
async function openChatWith(receiver) {
  try {
    currentPeer = receiver;
    const res = await fetch(`http://localhost:8080/api/users/${encodeURIComponent(receiver)}/public-key`);
    if (!res.ok) throw new Error("Không thể lấy public key của đối phương");
    const data = await res.json();
    if (!data.publicKey) {
      alert(`⚠️ ${receiver} chưa chia sẻ khóa công khai.`);
      return;
    }

    let peerJwk = data.publicKey;
    if (typeof peerJwk === "string") peerJwk = JSON.parse(peerJwk);
    await deriveSharedKey(peerJwk, receiver);
    await loadChatHistory(username, receiver);
  } catch (err) {
    console.error("❌ openChatWith error:", err);
    alert("Không thể thiết lập khóa để xem lịch sử chat.");
  }
}

// ===========================
// 💾 Backup & Restore
// ===========================
window.exportBackup = async function () {
  if (!keyPair?.privateKey) return alert("⚠️ Chưa có khóa cá nhân để xuất!");

  const privJwk = await crypto.subtle.exportKey("jwk", keyPair.privateKey);
  const pubJwk = await crypto.subtle.exportKey("jwk", keyPair.publicKey);

  const allKeys = {};
  for (let i = 0; i < localStorage.length; i++) {
    const k = localStorage.key(i);
    if (k.startsWith(`kc:${username}:`)) {
      allKeys[k] = JSON.parse(localStorage.getItem(k));
    }
  }

  const backup = {
    username,
    createdAt: new Date().toISOString(),
    keypair: { publicKey: pubJwk, privateKey: privJwk },
    keychains: allKeys
  };
  const blob = new Blob([JSON.stringify(backup, null, 2)], { type: "application/json" });
  const a = document.createElement("a");
  a.href = URL.createObjectURL(blob);
  a.download = `${username}_backup_keychain.json`;
  a.click();
  URL.revokeObjectURL(a.href);

  alert("✅ Đã xuất file backup keychain thành công!");
};

window.importBackup = async function (input) {
  const file = input.files[0];
  if (!file) return alert("⚠️ Chưa chọn file backup!");

  try {
    const text = await file.text();
    const backup = JSON.parse(text);

    if (!backup.keypair?.privateKey || !backup.keychains)
      return alert("❌ File backup không hợp lệ!");

    const pubKey = await crypto.subtle.importKey("jwk", backup.keypair.publicKey, { name: "ECDH", namedCurve: "P-256" }, true, []);
    const privKey = await crypto.subtle.importKey("jwk", backup.keypair.privateKey, { name: "ECDH", namedCurve: "P-256" }, true, ["deriveKey"]);

    keyPair = { publicKey: pubKey, privateKey: privKey };
    await saveKeyPair(keyPair);

    for (const [k, v] of Object.entries(backup.keychains)) {
      localStorage.setItem(k, JSON.stringify(v));
    }

    alert("✅ Đã khôi phục keychain & private key thành công!");
  } catch (err) {
    console.error("❌ importBackup error:", err);
    alert("❌ File backup lỗi hoặc không hợp lệ!");
  }
};

// ===========================
// 💬 Tin nhắn hệ thống
// ===========================
function addSystemMessage(text) {
  const list = document.getElementById("messages");
  if (!list) return;
  const div = document.createElement("div");
  div.classList.add("system-message");
  div.textContent = text;
  list.appendChild(div);
  list.scrollTop = list.scrollHeight;
}
