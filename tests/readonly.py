"""Regression checks for the vault boundary, complemented by Android intent tests."""
from pathlib import Path
import re
src = '\n'.join(p.read_text() for p in Path("src").glob("*.java"))
gallery=Path('src/GallerySave.java').read_text()
assert 'save(Context context,Bitmap bitmap)' in gallery
assert 'Uri owned=media.insert(MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY),values)' in gallery
assert '"Pictures/kukuO"' in gallery and 'if(!done)media.delete(owned,null,null)' in gallery
assert 'Uri.parse' not in gallery and 'DocumentsContract' not in gallery
# The migration package goes only to a user-chosen CREATE_DOCUMENT destination.
migration=Path('src/Migration.java').read_text()
dest='a.getContentResolver().openOutputStream(uri,"w")'
assert 'request==EXPORT?Intent.ACTION_CREATE_DOCUMENT:Intent.ACTION_OPEN_DOCUMENT' in migration
assert 'if(save&&insideLibrary(uri))' in migration and migration.index('if(save&&insideLibrary(uri))')<migration.index(dest)
assert migration.count(dest)==1
src=src.replace(dest,'')
assert src.count('openOutputStream(')==1 and 'media.openOutputStream(owned)' in gallery
src=src.replace('media.openOutputStream(owned)','')
for forbidden in ['FLAG_GRANT_WRITE_URI_PERMISSION','openOutputStream(', 'createDocument(', 'deleteDocument(', 'renameDocument(', 'moveDocument(', 'removeDocument(', 'copyDocument(', 'openFileDescriptor(', 'getExternalStorageDirectory(']:
    assert forbidden not in src, forbidden
assert src.count('ACTION_OPEN_DOCUMENT_TREE') == src.count('ACTION_OPEN_DOCUMENT_TREE).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)') == 1
assert 'takePersistableUriPermission(t,Intent.FLAG_GRANT_READ_URI_PERMISSION)' in src
assert src.count('openAssetFileDescriptor(')==1
assert 's.cr.openAssetFileDescriptor(s.uri(doc),"r")' in src
src=src.replace('s.cr.openAssetFileDescriptor(s.uri(doc),"r")','')
for api in re.findall(r'\b(?:cr|getContentResolver\(\))\.(\w+)\(',src):
    assert api in {'query','openInputStream','takePersistableUriPermission','releasePersistableUriPermission','registerContentObserver','unregisterContentObserver','getPersistedUriPermissions'},api
assert '<uses-permission' not in Path('AndroidManifest.xml').read_text()
print("PASS: vault resolver access, read-only tree grants and manifest")

assert 'releasePersistableUriPermission(t,Intent.FLAG_GRANT_READ_URI_PERMISSION)' in src
for flag in ('setAllowFileAccess(false)', 'setAllowContentAccess(false)', 'setAllowFileAccessFromFileURLs(false)', 'setAllowUniversalAccessFromFileURLs(false)', 'setBlockNetworkLoads(true)'):
    assert flag in src,flag
assert 'addJavascriptInterface(' not in src
print('PASS: offline WebView restrictions and no native JS bridge')
