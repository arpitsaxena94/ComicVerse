# ComicVerse: Cover Images + Series

## Cover images
- Admin > Comics > Add comic / Edit comic now includes a Cover image field.
- Accepted image formats: JPG, PNG, WEBP. Maximum 5 MB.
- Images are saved under `app.storage.path` and served from `/api/covers/{productId}`.
- The image file path is never serialized into the public product JSON.
- Existing comics without an uploaded cover continue to use the category-based gradient cover.

## Series
- Add a Series name (for example, `Shadow Chronicles`) and optional Series number (1, 2, 3...).
- Products with the same series name are grouped by the storefront Series filter.
- Search also matches the series name.
- Existing products can be edited and assigned to a series later.
- Hibernate `ddl-auto=update` adds the new nullable columns to the existing database automatically.

## Update / run
1. Replace your current project with this updated project (or copy the changed files).
2. Run `mvn clean spring-boot:run`.
3. Sign in as admin, open Comics, add/edit a comic and select its cover image.
4. Set the same series name for every book in a series; use the correct series number.

## Production note
For Render, mount a persistent disk at the configured `STORAGE_PATH`; cover images and book files are stored there. Without persistent storage, uploaded files can disappear after redeploy/restart.
