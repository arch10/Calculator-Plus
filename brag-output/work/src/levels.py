import numpy as np,sys,wave
w=wave.open(sys.argv[1]);a=np.frombuffer(w.readframes(w.getnframes()),'<i2').reshape(-1,2).mean(1)/32768;sr=48000;bt=60/130
print('beats   rms   sub<120  120-500  .5-2k  2-6k  >6k   (dB rel. to section total)')
for b in range(0,54,4):
    x=a[int(b*bt*sr):int((b+4)*bt*sr)];X=np.abs(np.fft.rfft(x*np.hanning(len(x))))**2;f=np.fft.rfftfreq(len(x),1/sr);T=X.sum()
    print(f'{b:2}-{b+4:2} {10*np.log10((x**2).mean()):6.1f}  '+'  '.join(f'{10*np.log10(X[(f>=lo)&(f<hi)].sum()/T):6.1f}' for lo,hi in[(0,120),(120,500),(500,2000),(2000,6000),(6000,24000)]))
