/**
 * @name Synthetic source
 * @version 1
 */
lx.on(lx.EVENT_NAMES.request, ({ source, action, info }) => new Promise((resolve, reject) => {
  if (!['wy', 'tx'].includes(source) || action !== 'musicUrl' || !info.musicInfo.songmid) {
    reject(Error('unsupported fixture')); return;
  }
  lx.request('https://api.example.invalid/fixture', { method: 'POST', body: { id: info.musicInfo.songmid } },
    (error, response, body) => {
      if (error || response.statusCode !== 200 || typeof body.fixture !== 'string') {
        reject(Error('missing synthetic response')); return;
      }
      resolve(body.fixture);
    });
}));
lx.send(lx.EVENT_NAMES.inited, {sources:{
  wy:{type:'music',actions:['musicUrl'],qualitys:['128k']},
  tx:{type:'music',actions:['musicUrl'],qualitys:['320k']}
}});
