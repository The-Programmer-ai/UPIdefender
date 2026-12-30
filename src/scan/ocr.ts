export async function readText(file: File): Promise<string> {
  const { createWorker } = await import('tesseract.js')
  const worker = await createWorker('eng')
  try { return (await worker.recognize(file)).data.text }
  finally { await worker.terminate() }
}
