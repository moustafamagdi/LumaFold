// Synthetic Xtream catalogue for local sort tests. No media or credentials required.
// Run with Node and adb reverse tcp:18755 tcp:18755 on an isolated emulator.
const http = require("node:http")
const group = [{category_id: 1, category_name: "Test"}]
const channels = [1, 2, 3, 4].map(stream_id => ({
  stream_id, category_id: 1, name: "Synthetic " + stream_id
}))
const data = {
  get_live_categories: group,
  get_live_streams: channels,
  get_vod_categories: group,
  get_vod_streams: [
    {stream_id: 900, name: "Sample Middle", added: "1700000000"},
    {stream_id: 200, name: "Sample Oldest", added: 0, date_added: "2021-04-03 01:02:03"},
    {stream_id: 10, name: "Sample Newest", created_at: "2025-05-10T00:00:00Z"}
  ].map(item => ({...item, category_id: 1, container_extension: "mp4"})),
  get_series_categories: group,
  get_series: [12, 101, 9].map(series_id => ({
    series_id, name: "Sample Series " + series_id, category_id: 1, added: "1700000000"
  }))
}
const server = http.createServer((req, res) => {
  if (req.url.startsWith("/xmltv.php")) return res.end("<tv/>")
  const action = new URL(req.url, "http://localhost").searchParams.get("action")
  res.setHeader("Content-Type", "application/json")
  res.end(JSON.stringify(action ? data[action] || [] : {user_info: {auth: 1, status: "Active"}}))
})
server.listen(18755, "127.0.0.1")
setTimeout(() => server.close(), 900000)
