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
    if (target?.matches('details')) target.open = true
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

  const share = document.getElementById('shareGuide')
  const feedback = document.getElementById('share-status')
  const download = document.querySelector('a[download="BlackYT-Android-Guide.html"]')
  function saveGuide() {
    download.click()
    feedback.textContent = 'Look in Downloads for BlackYT-Android-Guide.html and attach that file to share the guide.'
  }
  share.addEventListener('click', async () => {
    if (!navigator.canShare || !navigator.share || !window.File) {
      saveGuide()
      return
    }
    share.disabled = true
    feedback.textContent = 'Preparing the guide…'
    try {
      const makeGuide = data => new File([data], download.download, {type: 'text/html'})
      if (!navigator.canShare({files: [makeGuide('<!doctype html>')]})) {
        saveGuide()
        return
      }
      // The release asset is an attachment. GitHub's tag also offers the exact file with CORS.
      const response = await fetch('https://raw.githubusercontent.com/ezzye/BlackYT/v0.8.0/website/BlackYT-Android-Guide.html', {
        credentials: 'omit', referrerPolicy: 'no-referrer'
      })
      if (!response.ok) throw new Error('Guide unavailable')
      const html = await response.arrayBuffer()
      const hash = await crypto.subtle.digest('SHA-256', html)
      const digest = Array.from(new Uint8Array(hash), byte => byte.toString(16).padStart(2, '0')).join('')
      if (digest !== 'da5e0c3075e879ca47bef0705bbc2bdb8055ef21a9ad8a0b0893e7bcbc19b56c') throw new Error('Guide mismatch')
      const files = [makeGuide(html)]
      if (!navigator.canShare({files})) {
        saveGuide()
        return
      }
      await navigator.share({files, title:'BlackYT for Android'})
      feedback.textContent = 'Share sheet closed.'
    } catch (error) {
      if (error.name === 'AbortError') feedback.textContent = 'Sharing cancelled.'
      else saveGuide()
    } finally {
      share.disabled = false
    }
  })
  share.hidden = false
})()
