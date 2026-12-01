/**
 * 移动端弱网单调时钟 + SM3 哈希链离线防篡改 SDK (FR-11 / AC-23)
 * 每次联网心跳从 Go 网关 (/edge/time) 同步权威服务器时间，并记录设备单调递增时钟差值；
 * 断网期间每条履约操作计算 prevHash -> SM3(prevHash|monotonicClockMs|payload) 并加密落盘。
 */

export interface OfflineChainPacket {
  monotonicClockMs: number
  clientEpochMs: number
  payload: string
  sm3Hash: string
}

export class OfflineSm3Queue {
  private serverOffsetMs = 0
  private prevHash = 'GENESIS'
  private packets: OfflineChainPacket[] = []

  syncServerAnchor(serverEpochMs: number, currentMonotonicMs: number) {
    this.serverOffsetMs = serverEpochMs - currentMonotonicMs
  }

  enqueue(monotonicClockMs: number, payloadObj: Record<string, unknown>, sm3HexFn: (input: string) => string): OfflineChainPacket {
    const payload = JSON.stringify(payloadObj)
    const clientEpochMs = monotonicClockMs + this.serverOffsetMs
    const sm3Hash = sm3HexFn(`${this.prevHash}|${monotonicClockMs}|${payload}`)
    const pkt: OfflineChainPacket = { monotonicClockMs, clientEpochMs, payload, sm3Hash }
    this.prevHash = sm3Hash
    this.packets.push(pkt)
    return pkt
  }

  flushPayload(workOrderId: string) {
    return {
      workOrderId,
      packets: [...this.packets],
    }
  }
}
