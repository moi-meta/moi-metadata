(library (moi-metadata)
  (export display-name directory-entries media-tags cover-art cover-rgba)
  (import (chezscheme) (only (moi canvas) make-bitmap))
  (define query-name (foreign-procedure __collect_safe "moi_player_name" (void* int int) int))
  (define query-art (foreign-procedure __collect_safe "moi_player_cover" (void* int int) int))
  (define copy-in (foreign-procedure "moi_metadata_copy" (void* u8* size_t) void*))
  (define copy-out (foreign-procedure "moi_metadata_copy" (u8* void* size_t) void*))
  ;; Neither the path nor the output may point into the moving Scheme heap
  ;; while a document provider or a decoder is blocking on a worker.
  (define (query path capacity fetch)
    (let* ([src (string->utf8 path)] [n (bytevector-length src)]
           [block (foreign-alloc (max n capacity))])
      (dynamic-wind
        void
        (lambda ()
          (copy-in block src n)
          (let ([size (fetch block n)])
            (and (positive? size)
                 (let ([bytes (make-bytevector size)])
                   (copy-out bytes block size) bytes))))
        (lambda () (foreign-free block)))))
  (define directory (foreign-procedure __collect_safe "moi_player_directory" (void* int int int) int))
  (define tags (foreign-procedure __collect_safe "moi_player_tags" (void* int int) int))
  (define (query-fields path capacity fetch)
    (unless (and (string? path) (positive? (string-length path)) (not (memv #\nul (string->list path))))
      (error 'metadata "invalid source"))
    (let ([bytes (query path capacity (lambda (ptr n) (fetch ptr n capacity)))])
      (and bytes
           (let* ([text (utf8->string bytes)] [len (string-length text)])
             (let loop ([i 0] [start 0] [out '()])
               (cond [(= i len) (reverse out)]
                     [(char=? (string-ref text i) #\nul)
                      (loop (+ i 1) (+ i 1) (cons (substring text start i) out))]
                     [else (loop (+ i 1) start out)]))))))
  (define directory-entries
    (case-lambda
      [(path) (list-directory path #f)]
      [(path mode)
       (unless (eq? mode 'versioned) (error 'directory-entries "expected 'versioned" mode))
       (list-directory path #t)]))
  (define (list-directory path versioned?)
    (let ([data (query-fields path 4194304
                  (lambda (ptr n size) (directory ptr n size (if versioned? 1 0))))])
      (and data
           (let loop ([xs data] [out '()])
             (if (null? (cdr xs)) (reverse out)
                 (let ([dir? (string=? (car xs) "d")] [path (cadr xs)] [name (caddr xs)])
                   (if versioned?
                       (let ([v (cadddr xs)])
                         (loop (cddddr xs) (cons (list dir? path name (and (not (string=? v "")) v)) out)))
                       (loop (cdddr xs) (cons (list dir? path name) out)))))))))
  (define (media-tags path)
    (let ([xs (query-fields path 16384 tags)])
      (and xs (= (length xs) 4)
           (let ([ms (string->number (cadddr xs))])
             (list (car xs) (cadr xs) (caddr xs)
                   (if (and (integer? ms) (positive? ms)) (/ ms 1000) 0))))))
  (define (cover-art path side)
    (let ([pixels (cover-rgba path side)])
      (and pixels (make-bitmap side side pixels))))
  (define (cover-rgba path side)
    (unless (and (string? path) (positive? (string-length path)) (not (memv #\nul (string->list path)))
                 (fixnum? side) (<= 1 side 1024))
      (error 'cover-art "expected a file selection and a square size from 1 to 1024"))
    (let ([size (* side side 4)])
      (query path size (lambda (block n) (if (zero? (query-art block n side)) 0 size)))))
  (define (display-name path)
    (unless (and (string? path) (positive? (string-length path)))
      (error 'display-name "expected a file path or content URI"))
    (if (not (and (>= (string-length path) 10) (string=? "content://" (substring path 0 10))))
        (path-last path)
        (let ([bytes (query path 4096 (lambda (block n) (query-name block n 4096)))])
          (and bytes (utf8->string bytes))))))
