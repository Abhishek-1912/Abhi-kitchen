import { useMutation } from '@tanstack/react-query';
import { api, errorMessage } from '../lib/api';

/** Pictures are uploaded to the kitchen's own server, which checks what the file really is. */
export function ImageInput({ label, value, onChange }: { label: string; value: string; onChange(url: string): void }) {
  const upload = useMutation({ mutationFn: (file: File) => api.admin.uploadImage(file), onSuccess: (saved) => onChange(saved.url) });
  return (
    <div className="stack tight">
      <label className="field">
        {label}
        <input type="file" accept="image/jpeg,image/png,image/webp" onChange={(e) => { const file = e.target.files?.[0]; if (file) upload.mutate(file); }} />
        <span className="hint">JPEG, PNG or WebP, up to 5 MB</span>
      </label>
      {upload.isPending ? <p className="muted small" role="status">Uploading…</p> : null}
      {upload.error ? <p className="small" role="alert">{errorMessage(upload.error)}</p> : null}
      {value ? (
        <div className="row">
          <img className="thumb" src={value} alt="" />
          <button type="button" className="btn quiet small" onClick={() => onChange('')}>Remove picture</button>
        </div>
      ) : null}
    </div>
  );
}
