// The APK, guide links, walkthrough text and ordinary site navigation also work without JavaScript.
(() => {
  const nav = document.querySelector('.nav')
  const menu = nav.querySelector('.menu')
  function setMenu(open) {
    nav.classList.toggle('open', open)
    menu.setAttribute('aria-expanded', String(open))
    menu.setAttribute('aria-label', open ? 'Close menu' : 'Open menu')
  }
  menu.addEventListener('click', () => setMenu(!nav.classList.contains('open')))
  document.addEventListener('click', event => {
    if (!menu.contains(event.target)) setMenu(false)
  })
  document.addEventListener('keydown', event => {
    if (event.key === 'Escape' && nav.classList.contains('open')) {
      setMenu(false)
      menu.focus()
    }
  })
  nav.addEventListener('focusout', event => {
    if (event.relatedTarget && !nav.contains(event.relatedTarget)) setMenu(false)
  })
  nav.classList.add('enabled')
  menu.hidden = false

  function openLinkedSection() {
    const target = document.getElementById(location.hash.slice(1))
    const panel = target?.closest('details')
    if (panel) panel.open = true
  }
  window.addEventListener('hashchange', openLinkedSection)
  openLinkedSection()

  const tour = document.querySelector('.tour-grid')
  const controls = tour.querySelector('.tour-controls')
  const steps = Array.from(controls.querySelectorAll('[data-step]'))
  const panels = steps.map(step => document.getElementById(step.getAttribute('aria-controls')))
  const advance = document.getElementById('advance')
  const zoom = document.getElementById('zoom')
  const enlarge = document.getElementById('enlarge')
  const zoomImage = document.getElementById('zoom-image')
  let current = 0

  function selectStep(index) {
    current = (index + steps.length) % steps.length
    steps.forEach((button, n) => {
      button.setAttribute('aria-pressed', String(n === current))
      panels[n].hidden = n !== current
    })
    panels[current].querySelector('img').loading = 'eager'
    advance.textContent = ['See the show', 'See episodes', 'See the tracklist', 'See playlist options', 'Start again'][current]
  }
  function revealStep(index) {
    selectStep(index)
    if (matchMedia('(max-width: 47rem)').matches) {
      const body = tour.querySelector('.tour-body')
      if (body.getBoundingClientRect().top < controls.getBoundingClientRect().bottom) {
        body.scrollIntoView({block: 'start'})
      }
    }
  }
  steps.forEach((step, index) => {
    step.addEventListener('click', () => revealStep(index))
    step.addEventListener('keydown', event => {
      const move = {ArrowLeft: index - 1, ArrowRight: index + 1, Home: 0, End: steps.length - 1}
      if (!Object.prototype.hasOwnProperty.call(move, event.key)) return
      event.preventDefault()
      revealStep(move[event.key])
      steps[current].focus()
    })
  })
  advance.addEventListener('click', () => {
    selectStep(current + 1)
    if (matchMedia('(max-width: 47rem)').matches) {
      steps[current].focus({preventScroll:true})
      tour.querySelector('.tour-body').scrollIntoView({block:'start'})
    }
  })
  if (typeof zoom.showModal === 'function') {
    enlarge.addEventListener('click', () => {
      const source = panels[current].querySelector('img')
      document.getElementById('zoom-title').textContent = panels[current].querySelector('h3').textContent
      zoomImage.src = source.src
      zoomImage.alt = source.alt
      zoom.showModal()
      zoom.scrollTop = 0
    })
    zoom.addEventListener('click', event => {
      if (event.target === zoom) zoom.close()
    })
  } else {
    enlarge.hidden = true
  }
  selectStep(0)
  tour.classList.add('enabled')
  controls.hidden = false
  tour.querySelector('.tour-nav').hidden = false

// The host may instrument HTML responses. These are the unmodified guide bytes.
  const save = document.getElementById('saveGuide')
  const share = document.getElementById('shareGuide')
  const feedback = document.getElementById('share-status')
  const expected = '60a2356474cf2910bda0654389d4e16d30f66eae34162d7ebb8726847a6f5219'
  let article
  async function loadGuide() {
    if (article) return article
    const response = await fetch(save.href, {credentials:'omit',referrerPolicy:'no-referrer'})
    if (!response.ok) throw new Error('Download failed')
    const data = await response.arrayBuffer()
    const hash = new Uint8Array(await crypto.subtle.digest('SHA-256', data))
    const value = Array.from(hash, b => b.toString(16).padStart(2,'0')).join('')
    if (value !== expected) throw new Error('Checksum failed')
    article = new File([data], save.download, {type:'text/html'})
    return article
  }
  function download(file) {
    const link = document.createElement('a')
    link.href = URL.createObjectURL(file)
    link.download = save.download
    document.body.appendChild(link)
    link.click()
    link.remove()
    setTimeout(() => URL.revokeObjectURL(link.href),60000)
  }
  let busy = false
  async function sendGuide(sharing) {
    if (busy) return
    busy = true
    share.disabled = true
    feedback.textContent = 'Checking the guide…'
    try {
      const file = await loadGuide()
      if (sharing) {
        const files = [file]
        try {
          if (navigator.share && navigator.canShare?.({files})) {
            await navigator.share({files, title:'Blackbird Radio Club · Android guide'})
            feedback.textContent = 'Share sheet closed.'
            return
          }
        } catch (err) {
          if (err.name === 'AbortError') {
            feedback.textContent = 'Sharing cancelled.'
            return
          }
        }
      }
      download(file)
      feedback.textContent = sharing
        ? 'Attach BRC-Android-Guide.html from Downloads to your message.'
        : 'Look for BRC-Android-Guide.html in Downloads. Open it in a browser to read offline.'
    } catch {
      feedback.textContent = 'We couldn’t check this copy. No file was saved. Try again or open the illustrated guide above.'
    } finally {
      busy = false
      share.disabled = false
    }
  }
  if (window.crypto?.subtle && window.File && window.fetch) {
    save.addEventListener('click', event => {
      if (event.ctrlKey || event.metaKey || event.shiftKey || event.altKey || event.button !== 0) return
      event.preventDefault()
      sendGuide(false)
    })
    share.addEventListener('click', () => sendGuide(true))
    share.hidden = false
  }
})()
