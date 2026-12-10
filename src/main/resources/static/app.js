(() => {
  const API_BASE = '/api/students';

  const form = document.getElementById('student-form');
  const formHeading = document.getElementById('form-heading');
  const formFeedback = document.getElementById('form-feedback');
  const studentIdInput = document.getElementById('student-id');
  const nameInput = document.getElementById('name');
  const emailInput = document.getElementById('email');
  const courseInput = document.getElementById('course');
  const submitBtn = document.getElementById('submit-btn');
  const cancelEditBtn = document.getElementById('cancel-edit-btn');

  const searchForm = document.getElementById('search-form');
  const searchInput = document.getElementById('search-input');
  const refreshBtn = document.getElementById('refresh-btn');
  const tbody = document.getElementById('students-tbody');
  const emptyState = document.getElementById('empty-state');
  const listStatus = document.getElementById('list-status');
  const studentCount = document.getElementById('student-count');

  const deleteDialog = document.getElementById('delete-dialog');
  const deleteDialogBody = document.getElementById('delete-dialog-body');
  const toastRegion = document.getElementById('toast-region');
  const srAnnouncer = document.getElementById('sr-announcer');

  let allStudents = [];
  let pendingDeleteStudent = null;
  let lastFocusedTrigger = null;

  // Fallback light-dismiss for <dialog closedby="any"> when unsupported
  if (!('closedBy' in HTMLDialogElement.prototype)) {
    const outside = (e, dialog) => {
      const r = dialog.getBoundingClientRect();
      return e.clientX < r.left || e.clientX > r.right || e.clientY < r.top || e.clientY > r.bottom;
    };
    let pressedOutside = false;
    deleteDialog.addEventListener('pointerdown', (e) => {
      pressedOutside = outside(e, deleteDialog);
    });
    deleteDialog.addEventListener('pointerup', (e) => {
      if (pressedOutside && outside(e, deleteDialog)) {
        deleteDialog.close();
      }
    });
  }

  // Fallback for :user-invalid when unsupported, plus ARIA sync for all browsers
  const supportsUserInvalid = CSS.supports('selector(:user-invalid)');
  const dirtyState = new WeakMap();
  const flagged = new WeakSet();
  const announced = new WeakSet();
  let announceTimer;
  let announcedField;

  const linkError = (el, shown) => {
    const errorId = el.dataset.error;
    if (!errorId) return;
    const ids = (el.getAttribute('aria-describedby') || '')
      .split(/\s+/)
      .filter((id) => id && id !== errorId);
    if (shown) ids.push(errorId);
    if (ids.length) el.setAttribute('aria-describedby', ids.join(' '));
    else el.removeAttribute('aria-describedby');
  };

  const spokenText = (node) => {
    const copy = node.cloneNode(true);
    copy.querySelectorAll('[aria-hidden="true"]').forEach((n) => n.remove());
    copy.querySelectorAll('[role="img"][aria-label]').forEach((n) => {
      n.replaceWith(`${n.getAttribute('aria-label')}: `);
    });
    return copy.textContent.replace(/\s+/g, ' ').trim();
  };

  const announceFieldError = (el) => {
    const error = document.getElementById(el.dataset.error);
    if (!error) return;
    const label = el.labels?.[0] ? `${spokenText(el.labels[0])}: ` : '';
    clearTimeout(announceTimer);
    srAnnouncer.textContent = '';
    announcedField = el;
    announceTimer = setTimeout(() => {
      srAnnouncer.textContent = label + spokenText(error);
    }, 500);
  };

  const validateTrimmedNonEmpty = (el) => {
    if (el.value.trim().length === 0) {
      el.setCustomValidity('Required');
    } else {
      el.setCustomValidity('');
    }
  };

  const syncAria = (el, announce = false, forceShow = false) => {
    if (!el.matches?.('#student-form input:not([type="hidden"])')) return;
    validateTrimmedNonEmpty(el);

    let invalid;
    if (supportsUserInvalid) {
      invalid = el.matches(':user-invalid') || (forceShow && !el.validity.valid);
      if (forceShow && !el.validity.valid) {
        el.classList.add('user-invalid-fallback');
        el.classList.remove('user-valid-fallback');
      } else if (el.validity.valid) {
        el.classList.remove('user-invalid-fallback');
      }
    } else {
      const state = dirtyState.get(el) || { hasInteracted: false, hasBlurred: false };
      invalid = (state.hasBlurred || forceShow) && !el.validity.valid;
      if (state.hasBlurred || forceShow) {
        el.classList.toggle('user-invalid-fallback', !el.validity.valid);
        el.classList.toggle('user-valid-fallback', el.validity.valid);
      } else {
        el.classList.remove('user-invalid-fallback', 'user-valid-fallback');
      }
    }

    if (invalid) {
      if (announce && !announced.has(el)) {
        announceFieldError(el);
        announced.add(el);
      }
      el.setAttribute('aria-invalid', 'true');
      linkError(el, true);
      flagged.add(el);
    } else if (flagged.has(el) || el.getAttribute('aria-invalid') !== 'true') {
      el.setAttribute('aria-invalid', 'false');
      linkError(el, false);
      flagged.delete(el);
      announced.delete(el);
      if (announcedField === el) {
        clearTimeout(announceTimer);
        srAnnouncer.textContent = '';
      }
    }
  };

  const resetValidationState = () => {
    for (const el of [nameInput, emailInput, courseInput]) {
      dirtyState.delete(el);
      flagged.delete(el);
      announced.delete(el);
      el.setCustomValidity('');
      el.classList.remove('user-invalid-fallback', 'user-valid-fallback');
      el.setAttribute('aria-invalid', 'false');
      linkError(el, false);
    }
  };

  [nameInput, emailInput, courseInput].forEach((el) => {
    el.setAttribute('aria-invalid', 'false');
    el.addEventListener('input', () => {
      const state = dirtyState.get(el) || { hasInteracted: false, hasBlurred: false };
      state.hasInteracted = true;
      dirtyState.set(el, state);
      validateTrimmedNonEmpty(el);
      if (el.validity.valid || state.hasBlurred) {
        syncAria(el);
      }
    });
    el.addEventListener('blur', () => {
      const state = dirtyState.get(el) || { hasInteracted: false, hasBlurred: false };
      state.hasBlurred = true;
      dirtyState.set(el, state);
      syncAria(el, true);
    });
  });

  const announce = (message) => {
    if (typeof document.ariaNotify === 'function') {
      document.ariaNotify(message);
    } else {
      srAnnouncer.textContent = '';
      requestAnimationFrame(() => {
        srAnnouncer.textContent = message;
      });
    }
  };

  const supportsPopover = Object.hasOwn(HTMLElement.prototype, 'popover');

  const showToast = (message, kind = 'success') => {
    if (deleteDialog.open) return;

    const toast = document.createElement('div');
    toast.className = `toast toast--${kind}`;

    const text = document.createElement('span');
    text.textContent = message;

    const closeBtn = document.createElement('button');
    closeBtn.type = 'button';
    closeBtn.className = 'btn btn-secondary btn-sm';
    closeBtn.textContent = 'Close';
    closeBtn.setAttribute('aria-label', 'Close notification');

    const removeToast = () => {
      if (supportsPopover && toast.matches(':popover-open')) {
        toast.hidePopover();
      }
      toast.remove();
    };

    let timer = setTimeout(removeToast, 4000);
    const pauseTimer = () => clearTimeout(timer);
    const resumeTimer = () => {
      clearTimeout(timer);
      timer = setTimeout(removeToast, 2500);
    };
    toast.addEventListener('focusin', pauseTimer);
    toast.addEventListener('focusout', resumeTimer);

    closeBtn.addEventListener('click', () => {
      clearTimeout(timer);
      removeToast();
    });

    toast.append(text, closeBtn);
    toastRegion.append(toast);

    if (supportsPopover) {
      toast.setAttribute('popover', 'manual');
      toast.showPopover();
    }
    announce(message);
  };

  const setFormFeedback = (message) => {
    if (!message) {
      formFeedback.hidden = true;
      formFeedback.textContent = '';
      return;
    }
    formFeedback.textContent = message;
    formFeedback.hidden = false;
  };

  const setEditMode = (student) => {
    studentIdInput.value = String(student.id);
    nameInput.value = student.name;
    emailInput.value = student.email;
    courseInput.value = student.course;
    formHeading.textContent = `Edit Student #${student.id}`;
    submitBtn.textContent = 'Save Changes';
    cancelEditBtn.hidden = false;
    setFormFeedback('');
    resetValidationState();
    nameInput.focus();
  };

  const clearEditMode = () => {
    form.reset();
    studentIdInput.value = '';
    formHeading.textContent = 'Add Student';
    submitBtn.textContent = 'Add Student';
    cancelEditBtn.hidden = true;
    setFormFeedback('');
    resetValidationState();
  };

  const renderStudents = () => {
    const query = searchInput.value.trim().toLowerCase();
    const filtered = allStudents.filter((s) => {
      if (!query) return true;
      return (
        String(s.id).includes(query) ||
        s.name.toLowerCase().includes(query) ||
        s.email.toLowerCase().includes(query) ||
        s.course.toLowerCase().includes(query)
      );
    });

    studentCount.textContent =
      allStudents.length === 1 ? '1 student' : `${allStudents.length} students`;

    tbody.replaceChildren();
    if (filtered.length === 0) {
      emptyState.hidden = false;
      emptyState.textContent = allStudents.length === 0
        ? 'No students added yet. Use the form to add the first student.'
        : 'No matching students found.';
      return;
    }

    emptyState.hidden = true;
    const fragment = document.createDocumentFragment();

    for (const student of filtered) {
      const tr = document.createElement('tr');

      const idTh = document.createElement('th');
      idTh.scope = 'row';
      idTh.textContent = `#${student.id}`;

      const nameTd = document.createElement('td');
      nameTd.textContent = student.name;

      const emailTd = document.createElement('td');
      emailTd.textContent = student.email;

      const courseTd = document.createElement('td');
      courseTd.textContent = student.course;

      const actionsTd = document.createElement('td');
      const actionsWrap = document.createElement('div');
      actionsWrap.className = 'row-actions';

      const editBtn = document.createElement('button');
      editBtn.type = 'button';
      editBtn.className = 'btn btn-secondary btn-sm';
      editBtn.textContent = 'Edit';
      editBtn.setAttribute('aria-label', `Edit ${student.name}`);
      editBtn.addEventListener('click', () => setEditMode(student));

      const deleteBtn = document.createElement('button');
      deleteBtn.type = 'button';
      deleteBtn.className = 'btn btn-danger btn-sm';
      deleteBtn.textContent = 'Delete';
      deleteBtn.setAttribute('aria-label', `Delete ${student.name}`);
      deleteBtn.addEventListener('click', () => {
        pendingDeleteStudent = student;
        lastFocusedTrigger = deleteBtn;
        deleteDialogBody.textContent = `Delete ${student.name} (${student.email})? This cannot be undone.`;
        deleteDialog.showModal();
      });

      actionsWrap.append(editBtn, deleteBtn);
      actionsTd.append(actionsWrap);

      tr.append(idTh, nameTd, emailTd, courseTd, actionsTd);
      fragment.append(tr);
    }

    tbody.append(fragment);
  };

  const extractErrorMessage = async (response, fallback) => {
    try {
      const data = await response.json();
      if (data && typeof data.message === 'string' && data.message.trim()) {
        return data.message;
      }
    } catch {
      // Ignore non-JSON error bodies
    }
    return fallback;
  };

  const fetchStudents = async () => {
    listStatus.textContent = 'Loading students...';
    listStatus.hidden = false;
    refreshBtn.disabled = true;

    try {
      const response = await fetch(API_BASE);
      if (!response.ok) {
        throw new Error(await extractErrorMessage(response, 'Failed to load students.'));
      }
      allStudents = await response.json();
      listStatus.hidden = true;
      renderStudents();
    } catch (error) {
      listStatus.textContent = error.message || 'Unable to reach the server.';
      listStatus.hidden = false;
    } finally {
      refreshBtn.disabled = false;
    }
  };

  form.addEventListener('submit', async (e) => {
    e.preventDefault();
    setFormFeedback('');

    const inputs = [nameInput, emailInput, courseInput];
    let firstInvalid = null;
    for (const input of inputs) {
      dirtyState.set(input, { hasInteracted: true, hasBlurred: true });
      syncAria(input, false, true);
      if (!input.validity.valid && !firstInvalid) {
        firstInvalid = input;
      }
    }

    if (firstInvalid) {
      firstInvalid.focus();
      return;
    }

    const editingId = studentIdInput.value.trim();
    const isEditing = editingId !== '';
    const payload = {
      name: nameInput.value.trim(),
      email: emailInput.value.trim(),
      course: courseInput.value.trim(),
    };

    submitBtn.disabled = true;
    submitBtn.textContent = isEditing ? 'Saving...' : 'Adding...';

    try {
      const response = await fetch(
        isEditing ? `${API_BASE}/${encodeURIComponent(editingId)}` : API_BASE,
        {
          method: isEditing ? 'PUT' : 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify(payload),
        }
      );

      if (!response.ok) {
        const message = await extractErrorMessage(response, 'Could not save student.');
        setFormFeedback(message);
        return;
      }

      const saved = await response.json();
      clearEditMode();
      await fetchStudents();
      showToast(
        isEditing ? `Updated ${saved.name}.` : `Added ${saved.name}.`,
        'success'
      );
    } catch {
      setFormFeedback('Network error while saving student. Make sure the server is running.');
    } finally {
      submitBtn.disabled = false;
      submitBtn.textContent = studentIdInput.value ? 'Save Changes' : 'Add Student';
    }
  });

  deleteDialog.addEventListener('close', async () => {
    const choice = deleteDialog.returnValue;
    deleteDialog.returnValue = '';

    const student = pendingDeleteStudent;
    pendingDeleteStudent = null;
    if (choice !== 'confirm' || !student) return;

    try {
      const response = await fetch(`${API_BASE}/${encodeURIComponent(student.id)}`, {
        method: 'DELETE',
      });
      if (!response.ok) {
        const message = await extractErrorMessage(response, 'Could not delete student.');
        showToast(message, 'error');
        return;
      }

      if (studentIdInput.value === String(student.id)) {
        clearEditMode();
      }
      await fetchStudents();
      showToast(`Deleted ${student.name}.`, 'success');
    } catch {
      showToast('Network error while deleting student.', 'error');
    } finally {
      if (lastFocusedTrigger && !document.contains(lastFocusedTrigger)) {
        searchInput.focus();
      }
      lastFocusedTrigger = null;
    }
  });

  cancelEditBtn.addEventListener('click', () => {
    clearEditMode();
    nameInput.focus();
  });

  searchForm.addEventListener('submit', (e) => {
    e.preventDefault();
    renderStudents();
  });

  searchInput.addEventListener('input', renderStudents);
  refreshBtn.addEventListener('click', fetchStudents);

  fetchStudents();
})();
