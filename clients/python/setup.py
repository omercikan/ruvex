from setuptools import find_packages, setup

setup(
    name="ruvex",
    version="1.0.0",
    description="Official Python SDK for Ruvex in-memory key-value store",
    long_description=open("README.md", encoding="utf-8").read(),
    long_description_content_type="text/markdown",
    packages=find_packages(include=["ruvex*"]),
    python_requires=">=3.8",
)
