/**
 * Material 4 - Ad-Blocker Core (Stub/Base)
 * Gerencia lista de domínios bloqueados e estatísticas de bloqueio.
 */
class M4AdBlocker {
  constructor() {
    this.enabled = true;
    this.blockedCount = 0;
    this.blocklist = [
      'doubleclick.net',
      'googlesyndication.com',
      'adservice.google.com',
      'analytics.example.com'
    ];
  }

  shouldBlock(url) {
    if (!this.enabled) return false;
    const hit = this.blocklist.some((domain) => url.includes(domain));
    if (hit) this.blockedCount += 1;
    return hit;
  }

  addDomain(domain) {
    const clean = domain.trim().toLowerCase();
    if (clean && !this.blocklist.includes(clean)) {
      this.blocklist.push(clean);
    }
  }

  toggle(state) {
    this.enabled = typeof state === 'boolean' ? state : !this.enabled;
    return this.enabled;
  }

  getStatus() {
    return {
      enabled: this.enabled,
      blockedCount: this.blockedCount,
      rulesCount: this.blocklist.length
    };
  }
}

window.M4AdBlocker = M4AdBlocker;
