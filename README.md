# nullbird.com

Source code and content of the nullbird.com website.

## License

This repository is dual-licensed:

- **Code** (HTML templates, CSS, JavaScript, server code, build scripts) is
  licensed under the [MIT License](LICENSE).
- **Content** (texts, articles, images and other media) is licensed under the
  [Creative Commons Attribution 4.0 International License](LICENSE-CONTENT)
  (CC BY 4.0).

The nullbird name and logo are not covered by either license. All rights
reserved.

## Building the static pages

Requires Java 17+ and Maven.

```sh
mvn package
```

This renders the site into `dist/`, which can be opened directly in a browser
or served by any web server.

## Layout

```
web/
  templates/   # shared layout and partials (also used by the blog server later)
  pages/       # one .mustache file per static page -> dist/<name>.html
  assets/      # css, images, js, copied as-is to dist/assets/
builder/       # Java tool that renders web/ into dist/
```

Templates use [Mustache](https://mustache.github.io/) with template
inheritance, rendered by [mustache.java](https://github.com/spullara/mustache.java).
A page looks like this:

```mustache
{{</templates/layout}}
  {{$title}}About - nullbird{{/title}}
  {{$description}}What nullbird does{{/description}}
  {{$content}}
    <h1>About</h1>
    <p>...</p>
  {{/content}}
{{//templates/layout}}
```

The leading `/` in `/templates/layout` makes the path start from `web/`, so it
works the same at any folder depth. The closing tag is `{{/` followed by that
same name, hence the double slash.

Variables available in every template:

- `{{root}}`: relative path to the site root (`./`, `../`, ...). Use it for
  links and assets: `href="{{root}}assets/css/main.css"`.
- `{{year}}`: the current year.
